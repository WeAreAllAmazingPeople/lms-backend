package be.winx.lms_backend.class_group.api;

import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClassGroupController.class)
@Import({SecurityConfig.class, ClassGroupMapper.class})
class ClassGroupControllerTest {
    private static final String CLASS_GROUPS_URI = "/api/class-groups";
    private static final String VALID_CLASS_GROUP_REQUEST_BODY = """
            {
                "name": "JAVAFIN_2026_09"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClassGroupService classGroupService;

    @Test
    void createClassGroup_withoutToken_returns401() throws Exception {
        mockMvc.perform(post(CLASS_GROUPS_URI)
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CLASS_GROUP_REQUEST_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void createClassGroup_asStudent_returns403() throws Exception {
        mockMvc.perform(post(CLASS_GROUPS_URI)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CLASS_GROUP_REQUEST_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void createClassGroup_withInvalidName_returns400() throws Exception {
        mockMvc.perform(post(CLASS_GROUPS_URI)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "026_09"
                                }
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentType(MediaType.APPLICATION_JSON),
                        jsonPath("$", hasSize(1)),
                        jsonPath("$[0].field").value("name"),
                        jsonPath("$[0].message").value("Name must follow the format <TOPIC>_YYYY_MM with uppercase letters, a 4-digit year, and a valid month (01-12).")
                );

        verifyNoInteractions(classGroupService);
    }

    @Test
    void createClassGroup_withDuplicateName_returns409() throws Exception {
        String nameDuplicate = "JAVAFIN_2026_09";

        when(classGroupService.createClassGroup(any(), any()))
                .thenThrow(new ConflictException("A class-group with name " + nameDuplicate + " already exists."));

        mockMvc.perform(post(CLASS_GROUPS_URI)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "%s"
                                }
                                """.formatted(nameDuplicate)))
                .andExpectAll(
                        status().isConflict(),
                        content().contentType(MediaType.APPLICATION_JSON),
                        jsonPath("$[0].message").value("A class-group with name " + nameDuplicate + " already exists.")
                );

        verify(classGroupService).createClassGroup(any(), any());
    }

    @Test
    void createClassGroup_withoutAuthentication_returns401() throws Exception {
        mockMvc.perform(post(CLASS_GROUPS_URI)
                        .accept(MediaType.APPLICATION_JSON)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "026_09"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void getClassGroupOverview_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(CLASS_GROUPS_URI + "/{classGroupId}", UUID.randomUUID())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void getClassGroupOverview_asAdmin_returns403() throws Exception {
        mockMvc.perform(get(CLASS_GROUPS_URI + "/{classGroupId}", UUID.randomUUID())
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classGroupService);
    }

    @Test
    void getClassGroupOverview_whenNotAMember_returns403() throws Exception {
        UUID classGroupId = UUID.randomUUID();
        when(classGroupService.getClassGroupOverview(any(), eq(classGroupId)))
                .thenThrow(new ForbiddenException("Not a member of this class group."));

        mockMvc.perform(get(CLASS_GROUPS_URI + "/{classGroupId}", classGroupId)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$[0].message").value("Not a member of this class group.")
                );
    }

    @Test
    void getClassGroupOverview_whenClassGroupDoesNotExist_returns404() throws Exception {
        UUID classGroupId = UUID.randomUUID();
        when(classGroupService.getClassGroupOverview(any(), eq(classGroupId)))
                .thenThrow(NotFoundException.classGroupNotFound(classGroupId));

        mockMvc.perform(get(CLASS_GROUPS_URI + "/{classGroupId}", classGroupId)
                        .with(jwt()
                                .jwt(token -> token.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$[0].message").value("ClassGroup with Id " + classGroupId + " not found.")
                );
    }

    @Test
    void getMyClassGroups_asCoach_returns403() throws Exception {
        mockMvc.perform(get(CLASS_GROUPS_URI + "/mine")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(classGroupService);
    }
}