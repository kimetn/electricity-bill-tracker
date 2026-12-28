package tracker;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.*;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("accounts")
@EnabledIfEnvironmentVariable(named="PG_CHECK",matches="true")
class AccountsTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired Accounts accounts;
    String token(MockHttpSession s)throws Exception{
        var result=mvc.perform(get("/api/session").session(s)).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
    MockHttpSession login(String name)throws Exception{
        var s=new MockHttpSession();
        String password=UUID.randomUUID().toString();
        String token=token(s);
        mvc.perform(post("/api/register").session(s).header("X-CSRF-TOKEN",token).param("username",name).param("password",password)).andExpect(status().isOk());
        mvc.perform(post("/api/login").session(s).header("X-CSRF-TOKEN",token).param("username",name).param("password",password)).andExpect(status().isNoContent());
        return s;
    }
    @Test void isolation()throws Exception{
        mvc.perform(get("/api/history")).andExpect(status().isUnauthorized());
        String id=UUID.randomUUID().toString().replace("-","");
        var first=login(id);
        mvc.perform(post("/api/budget").session(first)).andExpect(status().isForbidden());
        var file=new MockMultipartFile("file","a.csv","text/csv",ApiTest.CSV.getBytes());
        mvc.perform(multipart("/api/files/upload").file(file).session(first).header("X-CSRF-TOKEN",token(first))).andExpect(status().isOk());
        mvc.perform(post("/api/budget").session(first).header("X-CSRF-TOKEN",token(first)).contentType("application/json")
           .content("{\"amount\":100,\"thresholds\":[50]}")).andExpect(status().isOk());
        var other=login("b"+id);
        mvc.perform(get("/api/history").session(other)).andExpect(jsonPath("$.bills.length()").value(0));
        var restored=new Accounts(json,new Notifications()).ledger(id).snapshot();
        assertEquals(1,restored.rows().size());
        assertEquals(100,restored.budget().amount().intValue());
    }
}
