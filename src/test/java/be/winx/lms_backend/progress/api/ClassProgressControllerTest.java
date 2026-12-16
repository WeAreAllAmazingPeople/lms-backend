package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.progress.service.ProgressService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClassProgressController.class)
@Import({SecurityConfig.class, ProgressMapper.class})
class ClassProgressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProgressService progressService;

    @Test
    void getClassProgress_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/class-groups/{id}/progress", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(progressService);
    }
}
