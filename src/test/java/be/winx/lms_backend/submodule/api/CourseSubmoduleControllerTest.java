package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.submodule.service.SubmoduleService;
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

@WebMvcTest(CourseSubmoduleController.class)
@Import({SecurityConfig.class, SubmoduleMapper.class})
class CourseSubmoduleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubmoduleService submoduleService;

    @Test
    void getSubmodulesForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/submodules", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submoduleService);
    }

    @Test
    void getSubmodulesForCourse_withInvalidModuleId_returns400() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/submodules", UUID.randomUUID())
                        .param("moduleId", "not-a-uuid")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("moduleId"));

        verifyNoInteractions(submoduleService);
    }

    @Test
    void getSubmodulesForCourse_withModuleId_getsOnlyTheSubmodulesOfThatModule() throws Exception {
        UUID userKeycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID moduleId = UUID.randomUUID();

        mockMvc.perform(get("/api/courses/{courseId}/submodules", courseId)
                        .param("moduleId", moduleId.toString())
                        .with(jwt().jwt(token -> token.subject(userKeycloakId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk());

        verify(submoduleService).getSubmodulesForCourseModule(userKeycloakId, courseId, moduleId);
        verify(submoduleService, never()).getSubmodulesForCourse(any(), any());
    }

    @Test
    void getSubmoduleForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/submodules/{submoduleId}", UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submoduleService);
    }
}
