package tracker;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.*;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc mvc;
    static final String CSV = "metadata\nTYPE,START DATE,END DATE,USAGE (kWh),COST,NOTES\nElectric billing,2025-01-01,2025-01-31,\"1,020\",$123.45";
    ResultActions postFile(String name, byte[] bytes) throws Exception {
        return mvc.perform(multipart("/api/files/upload").file(new MockMultipartFile("file",name,"application/octet-stream",bytes)));
    }
    byte[] zip(String name) throws Exception {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(name));
            zip.write(CSV.getBytes());
        }
        return out.toByteArray();
    }
    @Test void valid() throws Exception {
        mvc.perform(get("/api/health")).andExpect(jsonPath("$.status").value("UP"));
        postFile("a.csv", CSV.getBytes()).andExpect(jsonPath("$.validated").value(1));
        postFile("a.zip", zip("data/a.csv")).andExpect(status().isOk());
    }
    @Test void invalid() throws Exception {
        for(String bad:new String[]{"", "invalid",CSV.replace("COST","missing"),CSV.replace("123.45","NaN")})
            postFile("a.csv",bad.getBytes()).andExpect(status().isBadRequest());
        postFile("a.pdf",CSV.getBytes()).andExpect(status().isBadRequest());
        for(byte[] bad:new byte[][]{zip("../data.csv"),zip("nested.zip"),"PKxxx".getBytes(),java.util.Arrays.copyOf(zip("a.csv"),80)})
            postFile("a.zip",bad).andExpect(status().isBadRequest());
        assertThrows(IllegalArgumentException.class,()->new ConEd(10).read("a.csv",CSV.getBytes()));
    }
    @Test @org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="LOCAL_CHECK",matches=".+")
    void localExports() throws Exception {
        try(var files=Files.list(Path.of(System.getenv("LOCAL_CHECK")))){
            Ledger ledger=new Ledger(); int count=0;
            for(Path f:files.filter(p->p.toString().endsWith(".csv")).toList()){
                var rows=new ConEd(10485760).read("x.csv",Files.readAllBytes(f)); count+=rows.size(); ledger.merge(rows); assertEquals(rows.size(),ledger.merge(rows).duplicates());
            }
            assertTrue(count>0); var h=ledger.merge(java.util.List.of()); System.out.println("Bills, days, incomplete: "+h.bills().size()+" "+h.days().size()+" "+h.days().stream().filter(d->d.missing()>0).count());
            System.out.println("Validated record count "+count);
        }
    }
}
