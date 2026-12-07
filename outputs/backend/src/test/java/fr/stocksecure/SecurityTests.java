package fr.stocksecure;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(Api.class) @Import(SecurityConfig.class)
class SecurityTests {
 @Autowired MockMvc mvc;
 @Test void endpointRequiresToken()throws Exception{mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());}
 @Test void healthIsPublic()throws Exception{mvc.perform(get("/api/health")).andExpect(status().isOk());}
}
