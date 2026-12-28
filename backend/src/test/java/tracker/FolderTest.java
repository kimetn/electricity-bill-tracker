package tracker;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FolderTest {
    @Test void scan(@TempDir Path folder)throws Exception{
        var importer=new FolderImport(Optional.empty(),new ConEd(10485760));
        var ledger=new Ledger();
        Files.writeString(folder.resolve("one.csv"),ApiTest.CSV);
        Files.writeString(folder.resolve("bad.zip"),"not valid");
        Files.writeString(folder.resolve("other.csv"),ApiTest.CSV);
        assertEquals(1,importer.scan(folder,ledger));
        assertEquals(1,ledger.imports.size());
        var saved=ledger.snapshot();
        var restored=new Ledger();
        restored.restore(saved);
        assertEquals(1,importer.scan(folder,restored));
        assertEquals(1,restored.imports.size());
        Files.writeString(folder.resolve("other.csv"),ApiTest.CSV.replace("123.45","140.00"));
        importer.scan(folder,restored);
        assertEquals(2,restored.imports.size());
        assertEquals(140,restored.snapshot().rows().getFirst().cost().intValue());
        assertTrue(importer.status(null,restored.merge(List.of())).stale());
        assertEquals(ApiTest.CSV,Files.readString(folder.resolve("one.csv")));
    }
}
