package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.service.SubmoduleService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SubmoduleController.class)
@Import({SecurityConfig.class, SubmoduleMapper.class})
class SubmoduleControllerTest {

    private static final String VALID_BODY = """
            {"name": "Object-Oriented Programming"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubmoduleService submoduleService;

    @Test
    void createSubmodule_asStudent_returns403() throws Exception {
        mockMvc.perform(post("/api/submodules")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submoduleService);
    }

    @Test
    void createSubmodule_withBlankName_returns400() throws Exception {
        mockMvc.perform(post("/api/submodules")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   "}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("name"));

        verifyNoInteractions(submoduleService);
    }

    @Test
    void getAllSubmodules_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/api/submodules")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submoduleService);
    }

    @Test
    void getSubmodule_asCoach_returnsTheSubmodule() throws Exception {
        UUID id = UUID.randomUUID();
        when(submoduleService.getSubmodule(id)).thenReturn(new Submodule("Object-Oriented Programming"));

        mockMvc.perform(get("/api/submodules/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH"))))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.name").value("Object-Oriented Programming"));
    }

    @Test
    void getSubmodule_whenItDoesNotExist_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(submoduleService.getSubmodule(id)).thenThrow(NotFoundException.submoduleNotFound(id));

        mockMvc.perform(get("/api/submodules/{id}", id)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSubmodule_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/api/submodules/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submoduleService);
    }
}
