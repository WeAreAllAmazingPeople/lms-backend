package be.winx.lms_backend.class_group.api;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CodelabClassGroupController.class)
@Import({SecurityConfig.class, ClassGroupMapper.class})
class CodelabClassGroupControllerTest {

    private static final String URI = "/api/codelabs/{codelabId}/class-groups";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClassGroupService classGroupService;

    @Test
    void getClassGroupsForCodelab_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(URI, UUID.randomUUID()).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void getClassGroupsForCodelab_asAdmin_returns403() throws Exception {
        mockMvc.perform(get(URI, UUID.randomUUID())
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void getClassGroupsForCodelab_asStudent_returns403() throws Exception {
        // Students go through their course (/api/courses/{courseId}/class-groups) instead.
        mockMvc.perform(get(URI, UUID.randomUUID())
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void getClassGroupsForCodelab_returnsIdAndNameOfEveryClass() throws Exception {
        UUID codelabId = UUID.randomUUID();
        ClassGroup classGroup = savedClassGroup("JAVA_2026_11");
        when(classGroupService.getClassGroupsForCodelab(eq(codelabId))).thenReturn(List.of(classGroup));

        mockMvc.perform(get(URI, codelabId)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$", hasSize(1)),
                        jsonPath("$[0].id").value(classGroup.getId().toString()),
                        jsonPath("$[0].name").value("JAVA_2026_11"));
    }

    @Test
    void getClassGroupsForCodelab_whenCodelabDoesNotExist_returns404() throws Exception {
        UUID codelabId = UUID.randomUUID();
        when(classGroupService.getClassGroupsForCodelab(eq(codelabId)))
                .thenThrow(NotFoundException.codelabNotFound(codelabId));

        mockMvc.perform(get(URI, codelabId)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$[0].message").value("Codelab with Id " + codelabId + " not found."));
    }

    private static ClassGroup savedClassGroup(String name) {
        User coach = new User(UUID.randomUUID(), "Coach", "coach@test.test", Role.COACH);
        ClassGroup classGroup = new ClassGroup(name, coach);
        ReflectionTestUtils.setField(classGroup, "id", UUID.randomUUID());
        return classGroup;
    }
}
