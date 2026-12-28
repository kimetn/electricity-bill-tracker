package tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.*;
import org.springframework.http.ResponseEntity;
import java.util.Map;

@SpringBootApplication(exclude=org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
public class Tracker {
    public static void main(String[] args) { SpringApplication.run(Tracker.class, args); }
}

@RestController
@RequestMapping("/api")
@CrossOrigin(origins="http://localhost:4200",allowCredentials="true")
class Api {
    private final ConEd parser;
    private final Notifications sms;
    Api(ConEd parser,Notifications sms) { this.parser = parser; this.sms=sms; }

    @PostMapping("/sms")
    Inbox inbox(jakarta.servlet.http.HttpSession session,@RequestBody(required=false) Preferences preferences,
                @RequestParam(name="preview",defaultValue="false") boolean preview){
        return sms.configure(ledger(session),preferences,preview);
    }

    @org.springframework.beans.factory.annotation.Autowired FolderImport folder;
    @GetMapping("/sync")
    SyncStatus sync(java.security.Principal user,jakarta.servlet.http.HttpSession session){
        return folder.status(user==null?null:user.getName(),history(session));
    }

    @GetMapping("/health")
    Map<String,String> health() { return Map.of("status","UP"); }

    @PostMapping("/files/upload")
    Object upload(@RequestParam("file") MultipartFile file, jakarta.servlet.http.HttpSession session) throws Exception {
        var rows=parser.read(file.getOriginalFilename(), file.getBytes());
        return Map.of("validated",rows.size(),"history",ledger(session).merge(rows));
    }

    @org.springframework.beans.factory.annotation.Autowired java.util.Optional<Accounts> accounts;
    Ledger ledger(jakarta.servlet.http.HttpSession session){
        if(accounts.isPresent())return accounts.get().ledger(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName());
        synchronized(session){
            if(session.getAttribute("ledger")==null) session.setAttribute("ledger",new Ledger());
            return (Ledger)session.getAttribute("ledger");
        }
    }

    @PostMapping("/budget")
    Dashboard budget(jakarta.servlet.http.HttpSession session,@RequestBody(required=false) Budget budget){
        return ledger(session).dashboard(budget);
    }

    @PostMapping("/forecast")
    Report forecast(jakarta.servlet.http.HttpSession session,
        @RequestParam(name="start",required=false) java.time.LocalDate start,
        @RequestParam(name="length",required=false) Integer length,
        @RequestBody(required=false) Prices prices){
        return Forecast.report(history(session),start,length,prices);
    }

    @GetMapping("/history")
    History history(jakarta.servlet.http.HttpSession session){
        return ledger(session).merge(java.util.List.of());
    }
}

@RestControllerAdvice
class Errors {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<?> large() { return ResponseEntity.status(413).body(Map.of("message","Upload exceeds server limit.")); }

    @ExceptionHandler({IllegalArgumentException.class, java.io.IOException.class,
        java.io.UncheckedIOException.class, MultipartException.class, java.time.DateTimeException.class})
    ResponseEntity<?> invalid() {
        return ResponseEntity.badRequest().body(Map.of("message",
            "Check CSV headers, dates, amounts and ZIP contents. Use a nonempty Con Edison export."));
    }
}
