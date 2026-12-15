package be.winx.lms_backend.module.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.module.service.ModuleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseModuleController.class)
@Import({SecurityConfig.class, ModuleMapper.class})
class CourseModuleControllerTest {

    private static final String LINK_PATH = "/api/courses/{courseId}/modules/{moduleId}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ModuleService moduleService;

    @Test
    void getModulesForCourse_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/modules", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(moduleService);
    }

    @Test
    void getModulesForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/modules", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(moduleService);
    }

    @Test
    void getModuleForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get(LINK_PATH, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(moduleService);
    }

    @Test
    void linkModule_asStudent_returns403() throws Exception {
        mockMvc.perform(put(LINK_PATH, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(moduleService);
    }

    @Test
    void unlinkModule_asStudent_returns403() throws Exception {
        mockMvc.perform(delete(LINK_PATH, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(moduleService);
    }
}
