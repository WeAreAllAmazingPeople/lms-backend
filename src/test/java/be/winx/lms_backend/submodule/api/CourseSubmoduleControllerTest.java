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

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    void getSubmoduleForCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/submodules/{submoduleId}", UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submoduleService);
    }
}
