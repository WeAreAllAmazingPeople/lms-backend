package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.progress.service.ProgressService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CodelabProgressController.class)
@Import({SecurityConfig.class, ProgressMapper.class})
class CodelabProgressControllerTest {

    private static final String PROGRESS_URL = "/api/courses/{courseId}/codelabs/{codelabId}/progress";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProgressService progressService;

    @Test
    void updateStatus_withoutStatus_returns400() throws Exception {
        mockMvc.perform(put(PROGRESS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("status"));

        verifyNoInteractions(progressService);
    }

    @Test
    void updateStatus_withUnknownStatus_returns400() throws Exception {
        mockMvc.perform(put(PROGRESS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "FINISHED"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(progressService);
    }
}
