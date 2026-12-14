package be.winx.lms_backend.user.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.common.exception.BusinessException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.ProvisionResult;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, UserMapper.class})
class UserControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void provisionCurrentUser_withStudentRole_whenUserAlreadyExists_returns200() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        User existing = new User(keycloakId, "Ada", "ada@example.com", Role.STUDENT);
        when(userService.provisionUser(any(), any(), any(), any())).thenReturn(new ProvisionResult(existing, false));

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token.subject(keycloakId.toString())
                        .claim("display_name", "Ada")
                        .claim("realm_access", Map.of("roles", List.of("student"))))))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Location"));

        verify(userService).provisionUser(eq(keycloakId), any(), any(), eq(Role.STUDENT));
    }

    @Test
    void provisionCurrentUser_withCoachRole_passesCoachToService() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        User existing = new User(keycloakId, "Ada", "ada@example.com", Role.COACH);
        when(userService.provisionUser(any(), any(), any(), any())).thenReturn(new ProvisionResult(existing, false));

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token
                        .subject(keycloakId.toString())
                        .claim("display_name", "Ada")
                        .claim("realm_access", Map.of("roles", List.of("coach"))))))
                .andExpect(status().isOk());

        verify(userService).provisionUser(eq(keycloakId), any(), any(), eq(Role.COACH));
    }

    @Test
    void provisionCurrentUser_withCoachAndStudentRole_passesCoachToService() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        User existing = new User(keycloakId, "Ada", "ada@example.com", Role.COACH);
        when(userService.provisionUser(any(), any(), any(), any())).thenReturn(new ProvisionResult(existing, false));

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token
                        .subject(keycloakId.toString())
                        .claim("display_name", "Ada")
                        .claim("realm_access", Map.of("roles", List.of("coach", "student"))))))
                .andExpect(status().isOk());

        verify(userService).provisionUser(eq(keycloakId), any(), any(), eq(Role.COACH));
    }

    @Test
    void provisionCurrentUser_withoutResourceAccess_returns403() throws Exception {
        UUID keycloakId = UUID.randomUUID();

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token
                        .subject(keycloakId.toString()))))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$[0].message").value("User with keycloakId " + keycloakId + " is missing fields in the access token.")
                );
    }

    @Test
    void provisionCurrentUser_withoutValidRoles_returns403() throws Exception {
        UUID keycloakId = UUID.randomUUID();

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token
                        .subject(keycloakId.toString())
                        .claim("realm_access", Map.of("roles", List.of("invalid"))))))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$[0].message").value("User with keycloakId " + keycloakId + " is missing valid role.")
                );
    }

    @Test
    void provisionCurrentUser_whenUserDoesNotExist_returns201() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        User existing = new User(keycloakId, "Ada", "ada@example.com", Role.STUDENT);
        when(userService.provisionUser(any(), any(), any(), any())).thenReturn(new ProvisionResult(existing, true));

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token.subject(keycloakId.toString())
                        .claim("display_name", "Ada")
                        .claim("realm_access", Map.of("roles", List.of("student"))))))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"));
    }

    @Test
    void provisionCurrentUser_withDisplayNameClaim_usesIt() throws Exception {
        provisionWithClaims(Map.of("display_name", "Ada", "name", "Ada Lovelace"));

        verify(userService).provisionUser(any(), eq("Ada"), any(), any());
    }

    @Test
    void provisionCurrentUser_withoutAnyName_returns403() throws Exception {
        UUID keycloakId = UUID.randomUUID();

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token
                        .subject(keycloakId.toString())
                        .claim("realm_access", Map.of("roles", List.of("student"))))))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$[0].message").value("User with keycloakId " + keycloakId + " is missing a display name in the access token.")
                );

        verifyNoInteractions(userService);
    }

    private void provisionWithClaims(Map<String, Object> claims) throws Exception {
        UUID keycloakId = UUID.randomUUID();
        User user = new User(keycloakId, "Ada", "ada@example.com", Role.STUDENT);
        when(userService.provisionUser(any(), any(), any(), any())).thenReturn(new ProvisionResult(user, true));

        mockMvc.perform(post("/api/users/me").with(jwt().jwt(token -> token
                        .subject(keycloakId.toString())
                        .claims(c -> c.putAll(claims))
                        .claim("realm_access", Map.of("roles", List.of("student"))))))
                .andExpect(status().isCreated());
    }

    @Test
    void provisionCurrentUser_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/users/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void getCurrentUser_whenUserExists_returns200() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        User existing = new User(keycloakId, "Ada", "ada@example.com", Role.STUDENT);
        ReflectionTestUtils.setField(existing, "id", id);
        when(userService.getUserByKeycloakId(keycloakId)).thenReturn(existing);

        mockMvc.perform(get("/api/users/me").with(jwt().jwt(token -> token.subject(keycloakId.toString()))))
                .andExpectAll(
                        status().isOk(),
                        content().contentType(MediaType.APPLICATION_JSON),
                        jsonPath("$.id").value(id.toString()),
                        jsonPath("$.displayName").value("Ada"),
                        jsonPath("$.email").value("ada@example.com"),
                        jsonPath("$.role").value(Role.STUDENT.toString())
                );
    }

    @Test
    void getCurrentUser_whenUserDoesNotExist_returns404() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId)).thenThrow(NotFoundException.userNotFoundByKeycloakId(keycloakId));

        mockMvc.perform(get("/api/users/me").with(jwt().jwt(token -> token.subject(keycloakId.toString()))))
                .andExpect(
                        status().isNotFound()
                );
    }

    @Test
    void getCurrentUser_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void updateCurrentUser_withValidBody_returns200WithUpdatedProfile() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        User updated = new User(keycloakId, "Ada Lovelace", "new@example.com", Role.STUDENT);
        when(userService.updateProfile(keycloakId, "Ada Lovelace", "new@example.com")).thenReturn(updated);

        mockMvc.perform(put("/api/users/me")
                        .with(jwt().jwt(token -> token.subject(keycloakId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName": "Ada Lovelace", "email": "new@example.com"}
                                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.displayName").value("Ada Lovelace"),
                        jsonPath("$.email").value("new@example.com")
                );
    }

    @Test
    void updateCurrentUser_withInvalidEmailAndBlankName_returns400() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .with(jwt().jwt(token -> token.subject(UUID.randomUUID().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName": " ", "email": "not-an-email"}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[?(@.field == 'email')].message").value("email is not valid"),
                        jsonPath("$[?(@.field == 'displayName')].message").value("display name is required")
                );

        verifyNoInteractions(userService);
    }

    @Test
    void updateCurrentUser_whenEmailAlreadyExists_returns409() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        when(userService.updateProfile(any(), any(), any()))
                .thenThrow(new BusinessException("email", "email already exists", HttpStatus.CONFLICT));

        mockMvc.perform(put("/api/users/me")
                        .with(jwt().jwt(token -> token.subject(keycloakId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName": "Ada", "email": "taken@example.com"}
                                """))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$[0].field").value("email"),
                        jsonPath("$[0].message").value("email already exists")
                );
    }

    @Test
    void updateCurrentUser_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void getUser_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/users/{userId}", UUID.randomUUID())
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    void getUser_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/api/users/{userId}", UUID.randomUUID())
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userService);
    }

    @Test
    void getUser_whenUserDoesNotExist_returns404() throws Exception {
        UUID nonExistingUserId = UUID.randomUUID();
        when(userService.getUserById(eq(nonExistingUserId)))
                .thenThrow(NotFoundException.userNotFoundById(nonExistingUserId));

        mockMvc.perform(get("/api/users/{userId}", nonExistingUserId)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$[0].message").value("User with id " + nonExistingUserId + " not found.")
                );
    }
}