package tracker;

import java.time.*;
import java.util.*;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;
import static tracker.ConEd.check;

record Preferences(String phone,boolean consent,LocalTime time,boolean warningsOnly){
    Preferences {
        if(consent) check(phone!=null && phone.matches("[+]1[2-9][0-9]{9}") && time!=null);
        else phone=null;
    }
}
record Notice(Instant created,String status,String text){}
record Inbox(boolean enabled,LocalTime time,boolean warningsOnly,List<Notice> history){}
interface Delivery { String deliver(String phone,String text); }

@Component
@EnableScheduling
class Notifications {
    private final Set<Ledger> sessions=Collections.newSetFromMap(new WeakHashMap<>());
    private final Delivery provider=(phone,text)->"SIMULATED";

    synchronized Inbox configure(Ledger ledger,Preferences input,boolean preview){
        if(input!=null){
            synchronized(ledger){ledger.preferences=input; ledger.persist.run();}
            if(input.consent())sessions.add(ledger); else sessions.remove(ledger);
        }
        if(preview)generate(ledger,ZonedDateTime.now(Ledger.NY),true,provider);
        var pref=ledger.preferences;
        return new Inbox(pref.consent(),pref.time(),pref.warningsOnly(),List.copyOf(ledger.history));
    }

    @Scheduled(fixedDelay=30000)
    synchronized void tick(){
        var now=ZonedDateTime.now(Ledger.NY);
        for(var ledger:sessions)generate(ledger,now,false,provider);
    }

    static void generate(Ledger ledger,ZonedDateTime now,boolean manual,Delivery delivery){
        synchronized(ledger){
        var pref=ledger.preferences;
        if(!pref.consent() || (!manual && now.toLocalTime().isBefore(pref.time())))return;
        var dashboard=ledger.dashboard(null);
        var p=dashboard.report().prediction();
        var a=dashboard.advice();
        if(p==null || a==null)return;
        if(!manual && !p.through().equals(now.toLocalDate().minusDays(1)))return;
        if(pref.warningsOnly() && a.over().signum()==0 && a.reached().isEmpty() && !a.unusual())return;
        if(!ledger.generated.add(p.through()))return;
        String text="Export through "+p.through()+": "+p.latestUsage()+" kWh, est. $"+p.latestCost()
            +". Budget $"+dashboard.budget().amount()+", est. spent $"+p.spent()+", remaining $"+a.remaining()
            +", projected $"+p.projected()+"."
            +(a.daily()==null?"":" Aim for $"+a.daily()+"/day.")
            +(a.over().signum()>0?" Projected over by $"+a.over()+".":"")
            +(a.reached().isEmpty()?"":" Thresholds (%) "+a.reached()+".")
            +(a.unusual()?" Unusually high usage.":"");
        String status;
        try { status=delivery.deliver(pref.phone(),text); }
        catch(RuntimeException ignored){status="FAILED";}
        ledger.history.addFirst(new Notice(now.toInstant(),status,text));
        if(ledger.history.size()>90)ledger.history.removeLast(); ledger.persist.run(); }
    }
}
