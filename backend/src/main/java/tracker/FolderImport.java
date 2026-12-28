package tracker;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

record SyncStatus(boolean enabled,Instant checked,int failed,LocalDate latest,boolean stale){}

@Component
class FolderImport {
    private final Optional<Accounts> accounts;
    private final ConEd parser;
    private final String directory=System.getenv("TRACKER_FOLDER");
    private final String key=System.getenv("TRACKER_FOLDER_KEY");
    private volatile String owner;
    private volatile Instant checked;
    private volatile int failures;

    FolderImport(Optional<Accounts> accounts,ConEd parser){
        this.accounts=accounts;
        this.parser=parser;
    }

    // The server operator binds an existing database account. HTTP clients cannot submit paths.
    @Scheduled(fixedDelayString="${tracker.poll-ms:60000}")
    void poll(){
        if(directory==null || key==null || accounts.isEmpty())return;
        try{
            owner=accounts.get().owner(key);
            failures=scan(Path.of(directory),accounts.get().ledger(owner));
        }catch(Exception ignored){failures=1;}
        checked=Instant.now();
    }

    int scan(Path root,Ledger ledger) throws IOException{
        if(!Files.isDirectory(root,LinkOption.NOFOLLOW_LINKS))throw new IOException();
        List<Path> paths;
        try(var list=Files.list(root)){
            paths=list.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))
                .filter(p->p.getFileName().toString().matches("(?i).+[.](csv|zip)"))
                .sorted(Comparator.comparingLong((Path p)->p.toFile().lastModified()).thenComparing(Path::toString)).toList();
        }
        int failed=0;
        for(Path path:paths){
            try(var input=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){
                long modified=Files.getLastModifiedTime(path).toMillis();
                byte[] data=input.readNBytes(5242881);
                if(data.length>5242880 || data.length!=Files.size(path) || modified!=Files.getLastModifiedTime(path).toMillis())throw new IOException();
                String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
                synchronized(ledger){
                    if(ledger.imports.contains(hash))continue;
                    var rows=parser.read(path.getFileName().toString(),data);
                    ledger.imports.add(hash);
                    try {ledger.merge(rows);}
                    catch(RuntimeException e){ledger.imports.remove(hash); throw e;}
                }
            }catch(Exception ignored){failed++;}
        }
        return failed;
    }

    SyncStatus status(String user,History history){
        var last=history.days().stream().filter(d->d.missing()==0).map(Day::date).max(LocalDate::compareTo).orElse(null);
        boolean enabled=user!=null && user.equals(owner);
        return new SyncStatus(enabled,enabled?checked:null,enabled?failures:0,last,
            last==null || last.isBefore(LocalDate.now(Ledger.NY).minusDays(1)));
    }
}
