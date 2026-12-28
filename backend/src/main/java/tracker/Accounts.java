package tracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Repository;
import static tracker.ConEd.check;

record Snapshot(List<Observation> rows,Budget budget,Preferences preferences,List<Notice> notices,Set<java.time.LocalDate> generated,Set<String> imports){}

@Repository
@Profile("accounts")
class Accounts implements UserDetailsService {
    private final String url=System.getenv("DB_URL"), user=System.getenv("DB_USER"), password=System.getenv("DB_PASSWORD");
    private final ObjectMapper json;
    private final Notifications sms;
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder(12);
    private final Map<String,Ledger> active=new ConcurrentHashMap<>();

    Accounts(ObjectMapper json,Notifications sms){
        this.json=json; this.sms=sms;
        check(url!=null && url.matches("jdbc:postgresql://(127[.]0[.]0[.]1|localhost):[0-9]+/[a-zA-Z0-9_]+"));
        Flyway.configure().dataSource(url,user,password).load().migrate();
    }
    private Connection open() throws SQLException { return DriverManager.getConnection(url,user,password); }

    void register(String name,String secret){
        check(name.matches("[a-zA-Z0-9_]{3,48}") && secret.length()>=12
            && secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72);
        try(var db=open();var insert=db.prepareStatement("INSERT INTO tracker_account(username,password_hash) VALUES (?,?) ON CONFLICT DO NOTHING")){
            insert.setString(1,name);
            insert.setString(2,encoder.encode(secret));
            check(insert.executeUpdate()==1);
        }catch(SQLException e){throw new IllegalStateException("Registration unavailable");}
    }

    public UserDetails loadUserByUsername(String name){
        try(var db=open();var query=db.prepareStatement("SELECT password_hash FROM tracker_account WHERE username=?")){
            query.setString(1,name);
            try(var result=query.executeQuery()){
                if(result.next())return User.withUsername(name).password("{bcrypt}"+result.getString(1)).roles("USER").build();
            }
        }catch(SQLException e){throw new IllegalStateException("Authentication unavailable");}
        throw new UsernameNotFoundException("Login failed");
    }

    String owner(String key) throws SQLException{
        try(var db=open();var query=db.prepareStatement("SELECT username FROM tracker_account WHERE folder_key=?::uuid")){
            query.setString(1,key);
            try(var result=query.executeQuery()){
                check(result.next());
                return result.getString(1);
            }
        }
    }

    Ledger ledger(String name){ return active.computeIfAbsent(name,this::load); }

    private Ledger load(String name){
        var ledger=new Ledger();
        try(var db=open();var query=db.prepareStatement("SELECT snapshot,revision FROM tracker_account WHERE username=?")){
            query.setString(1,name);
            try(var result=query.executeQuery()){
                check(result.next());
                String state=result.getString(1);
                if(state!=null){
                    var snapshot=json.readValue(state,Snapshot.class);
                    ledger.restore(snapshot);
                    sms.configure(ledger,snapshot.preferences(),false);
                }
                ledger.revision=result.getLong(2);
                ledger.persist=()->save(name,ledger);
                return ledger;
            }
        }catch(Exception e){throw new IllegalStateException("Account data unavailable");}
    }

    private void save(String name,Ledger ledger){
        try(var db=open();var write=db.prepareStatement("UPDATE tracker_account SET snapshot=?::jsonb,revision=revision+1 WHERE username=? AND revision=?")){
            write.setString(1,json.writeValueAsString(ledger.snapshot()));
            write.setString(2,name);
            write.setLong(3,ledger.revision);
            if(write.executeUpdate()!=1)throw new SQLException();
            ledger.revision++;
        }catch(Exception e){
            active.remove(name);
            throw new IllegalStateException("Could not save. Reload before retrying.");
        }
    }
}
