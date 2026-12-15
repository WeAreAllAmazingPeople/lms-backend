package be.winx.lms_backend.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * The user behind the current request, for code that has no {@code @AuthenticationPrincipal Jwt}
 * parameter, such as MCP tools.
 * <p>
 * Spring Security stores the validated token in {@link SecurityContextHolder} for the thread that handles
 * the request. The MCP server is stateless, so tools run on that same thread and see the same user.
 */
@Component
public class CurrentUser {

    /**
     * The Keycloak id of the caller (the {@code sub} claim of the access token).
     *
     * @throws IllegalStateException when called outside an authenticated request
     */
    public UUID keycloakId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user for the current request.");
        }
        return UUID.fromString(authentication.getName());
    }
}
