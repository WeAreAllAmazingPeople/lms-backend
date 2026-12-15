package be.winx.lms_backend.user.service;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.security.CurrentUser;
import be.winx.lms_backend.user.domain.Role;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

/**
 * Reads the caller's profile from their Keycloak access token, for provisioning (see
 * {@link UserService#provisionCurrentUser()}). REST and MCP both provision through that method, so both create
 * users from exactly the same claims.
 */
@Component
public class TokenClaims {

    private static final String DISPLAY_NAME_CLAIM = "display_name";
    private static final String EMAIL_CLAIM = "email";
    private static final String REALM_ACCESS_CLAIM = "realm_access";
    private static final String ROLES_KEY = "roles";

    private final CurrentUser currentUser;

    public TokenClaims(CurrentUser currentUser) {
        this.currentUser = currentUser;
    }

    /**
     * @throws ForbiddenException when the token has no display name
     */
    public String displayName() {
        Jwt jwt = currentUser.jwt();
        String displayName = jwt.getClaimAsString(DISPLAY_NAME_CLAIM);
        if (displayName == null || displayName.isBlank()) {
            throw new ForbiddenException("User with keycloakId " + jwt.getSubject() + " is missing a display name in the access token.");
        }
        return displayName.trim();
    }

    public String email() {
        return currentUser.jwt().getClaimAsString(EMAIL_CLAIM);
    }

    /**
     * The highest LMS role among the token's realm roles: a user who is both coach and student is a coach.
     *
     * @throws ForbiddenException when the token has no realm roles, or none of them is an LMS role
     */
    public Role role() {
        Jwt jwt = currentUser.jwt();
        Map<String, Object> realmAccess = jwt.getClaimAsMap(REALM_ACCESS_CLAIM);
        if (realmAccess == null
                || !(realmAccess.get(ROLES_KEY) instanceof Collection<?> roles)) {
            throw new ForbiddenException("User with keycloakId " + jwt.getSubject() + " is missing fields in the access token.");
        }

        return roles.stream()
                .map(Object::toString)
                .map(name -> name.toUpperCase(Locale.ROOT))
                .flatMap(name -> Arrays.stream(Role.values())
                        .filter(role -> role.name().equals(name)))
                .max(Comparator.naturalOrder())
                .orElseThrow(() -> new ForbiddenException("User with keycloakId " + jwt.getSubject() + " is missing valid role."));
    }
}
