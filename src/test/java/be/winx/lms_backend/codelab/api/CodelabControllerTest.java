package be.winx.lms_backend.codelab.api;

import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CodelabController.class)
@Import({SecurityConfig.class, CodelabMapper.class})
class CodelabControllerTest {

    private static final String VALID_BODY = """
            {"name": "Create a class", "description": "Learn how to create a class."}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CodelabService codelabService;

    @Test
    void createCodelab_withBlankName_returns400() throws Exception {
        mockMvc.perform(post("/api/codelabs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   ", "description": "Learn how to create a class."}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("name"));

        verifyNoInteractions(codelabService);
    }

    @Test
    void updateCodelab_withTooLongDescription_returns400() throws Exception {
        mockMvc.perform(put("/api/codelabs/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Create a class", "description": "%s"}
                                """.formatted("a".repeat(1001))))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("description"));

        verifyNoInteractions(codelabService);
    }

}
