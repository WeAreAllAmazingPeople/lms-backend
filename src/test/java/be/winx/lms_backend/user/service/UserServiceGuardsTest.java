package be.winx.lms_backend.user.service;

import be.winx.lms_backend.common.security.CurrentUser;
import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;
import java.util.stream.Stream;

import static be.winx.lms_backend.common.security.Callers.assertDenied;
import static be.winx.lms_backend.common.security.Callers.assertRejected;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The guards on {@link UserService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, UserService.class})
class UserServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private KeycloakUserService keycloakUserService;

    @MockitoBean
    private CurrentUser currentUser;

    @MockitoBean
    private TokenClaims tokenClaims;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(userRepository, keycloakUserService, currentUser, tokenClaims);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("getUserById", "STUDENT", s -> s.getUserById(ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<UserService> call) {
        assertDenied(userService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("updateCurrentUserProfile", "displayName", s -> s.updateCurrentUserProfile(" ", "ada@example.com")),
                invalid("updateCurrentUserProfile", "displayName", s -> s.updateCurrentUserProfile("a".repeat(256), "ada@example.com")),
                invalid("updateCurrentUserProfile", "email", s -> s.updateCurrentUserProfile("Ada", "not-an-email"))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<UserService> call) {
        assertRejected(userService, "STUDENT", call, parameter);
    }

    /** Methods for "any signed-in user" still need a signed-in user. */
    @Test
    void callWithoutCaller_isRefused() {
        assertThatThrownBy(() -> userService.getCurrentUser())
                .isInstanceOf(AuthenticationCredentialsNotFoundException.class);
    }

    private static Arguments denied(String method, String role, ServiceCall<UserService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<UserService> call) {
        return Arguments.of(method, parameter, call);
    }
}
