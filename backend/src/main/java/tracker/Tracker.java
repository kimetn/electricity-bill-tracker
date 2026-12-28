package tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.*;
import org.springframework.http.ResponseEntity;
import java.util.Map;

@SpringBootApplication
public class Tracker {
    public static void main(String[] args) { SpringApplication.run(Tracker.class, args); }
}

@RestController
@RequestMapping("/api")
@CrossOrigin(origins="http://localhost:4200")
class Api {
    private final ConEd parser;
    Api(ConEd parser) { this.parser = parser; }

    @GetMapping("/health")
    Map<String,String> health() { return Map.of("status","UP"); }

    @PostMapping("/files/upload")
    Object upload(@RequestParam("file") MultipartFile file) throws Exception {
        return Map.of("validated", parser.read(file.getOriginalFilename(), file.getBytes()).size());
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
