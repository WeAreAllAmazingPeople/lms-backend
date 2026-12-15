package be.winx.lms_backend.codelab.api;

import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseCodelabController.class)
@Import({SecurityConfig.class, CodelabMapper.class})
class CourseCodelabControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CodelabService codelabService;

    @Test
    void getCodelabsForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/codelabs", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(codelabService);
    }

    @Test
    void getCodelabsForCourse_withInvalidSubmoduleId_returns400() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/codelabs", UUID.randomUUID())
                        .param("submoduleId", "not-a-uuid")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("submoduleId"));

        verifyNoInteractions(codelabService);
    }

    @Test
    void getCodelabsForCourse_withSubmoduleId_getsOnlyTheCodelabsOfThatSubmodule() throws Exception {
        UUID userKeycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID submoduleId = UUID.randomUUID();

        mockMvc.perform(get("/api/courses/{courseId}/codelabs", courseId)
                        .param("submoduleId", submoduleId.toString())
                        .with(jwt().jwt(token -> token.subject(userKeycloakId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk());

        verify(codelabService).getCodelabsForCourseSubmodule(userKeycloakId, courseId, submoduleId);
        verify(codelabService, never()).getCodelabsForCourse(any(), any());
    }

    @Test
    void getCodelabByIdForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/codelabs/{codelabId}", UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(codelabService);
    }
}
