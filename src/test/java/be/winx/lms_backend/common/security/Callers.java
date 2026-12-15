package be.winx.lms_backend.common.security;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Assertions for service guards tests (see {@link ServiceGuardsTestConfig}). The caller is put in the security
 * context with authority {@code ROLE_<role>}, just like the token converter in {@code SecurityConfig} does for a
 * Keycloak token, and removed afterwards.
 */
public final class Callers {

    private Callers() {
    }

    /** The call, made by a user with the given role, is refused before the service does anything. */
    public static <S> void assertDenied(S service, String role, ServiceCall<S> call) {
        assertThatThrownBy(() -> runAs(role, service, call))
                .isInstanceOf(AccessDeniedException.class);
    }

    /** The call, made by a user with the given role, is rejected because the named parameter is invalid. */
    public static <S> void assertRejected(S service, String role, ServiceCall<S> call, String parameter) {
        assertThatThrownBy(() -> runAs(role, service, call))
                .isInstanceOfSatisfying(ConstraintViolationException.class, e ->
                        assertThat(e.getConstraintViolations())
                                .extracting(ConstraintViolation::getPropertyPath)
                                .anySatisfy(path -> assertThat(path.toString()).endsWith(parameter)));
    }

    private static <S> void runAs(String role, S service, ServiceCall<S> call) throws Throwable {
        SecurityContextHolder.getContext()
                .setAuthentication(new TestingAuthenticationToken("caller", null, "ROLE_" + role));
        try {
            call.invoke(service);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
