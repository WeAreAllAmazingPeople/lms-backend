package be.winx.lms_backend.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * The user behind the current request, as proven by the validated access token.
 * <p>
 * Services ask this component who the caller is, instead of taking a user id as a parameter: a controller or an
 * MCP tool can then never act on behalf of someone else, by mistake or because an AI passed another id.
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
        return UUID.fromString(authentication().getName());
    }

    /**
     * The caller's access token, for reading claims such as the display name.
     *
     * @throws IllegalStateException when called outside a request authenticated with a JWT
     */
    public Jwt jwt() {
        if (!(authentication().getPrincipal() instanceof Jwt jwt)) {
            throw new IllegalStateException("The current request is not authenticated with an access token.");
        }
        return jwt;
    }

    private static Authentication authentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user for the current request.");
        }
        return authentication;
    }
}
