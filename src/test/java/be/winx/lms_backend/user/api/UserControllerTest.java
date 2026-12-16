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
    void provisionCurrentUser_whenUserAlreadyExists_returns200() throws Exception {
        User existing = new User(UUID.randomUUID(), "Ada", "ada@example.com", Role.STUDENT);
        when(userService.provisionCurrentUser()).thenReturn(new ProvisionResult(existing, false));

        mockMvc.perform(post("/api/users/me").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Location"));
    }

    @Test
    void provisionCurrentUser_whenUserDoesNotExist_returns201() throws Exception {
        User existing = new User(UUID.randomUUID(), "Ada", "ada@example.com", Role.STUDENT);
        when(userService.provisionCurrentUser()).thenReturn(new ProvisionResult(existing, true));

        mockMvc.perform(post("/api/users/me").with(jwt()))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"));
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
        when(userService.getCurrentUser()).thenReturn(existing);

        mockMvc.perform(get("/api/users/me").with(jwt()))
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
        when(userService.getCurrentUser()).thenThrow(NotFoundException.userNotFoundByKeycloakId(keycloakId));

        mockMvc.perform(get("/api/users/me").with(jwt()))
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
        when(userService.updateCurrentUserProfile("Ada Lovelace", "new@example.com")).thenReturn(updated);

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
        when(userService.updateCurrentUserProfile(any(), any()))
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