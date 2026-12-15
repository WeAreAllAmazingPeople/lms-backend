package be.winx.lms_backend.user.api;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenClaimsTest {

    private final TokenClaims tokenClaims = new TokenClaims();
    private final UUID keycloakId = UUID.randomUUID();

    @Test
    void role_withCoachAndStudentRole_returnsCoach() {
        Jwt jwt = token(claims -> claims.put("realm_access", Map.of("roles", List.of("coach", "student"))));

        assertThat(tokenClaims.role(jwt)).isEqualTo(Role.COACH);
    }

    @Test
    void role_withoutRealmAccess_throwsForbidden() {
        Jwt jwt = token(claims -> { });

        assertThatThrownBy(() -> tokenClaims.role(jwt))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId " + keycloakId + " is missing fields in the access token.");
    }

    @Test
    void role_withoutLmsRole_throwsForbidden() {
        Jwt jwt = token(claims -> claims.put("realm_access", Map.of("roles", List.of("invalid"))));

        assertThatThrownBy(() -> tokenClaims.role(jwt))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId " + keycloakId + " is missing valid role.");
    }

    @Test
    void displayName_usesDisplayNameClaimNotName() {
        Jwt jwt = token(claims -> {
            claims.put("display_name", " Ada ");
            claims.put("name", "Ada Lovelace");
        });

        assertThat(tokenClaims.displayName(jwt)).isEqualTo("Ada");
    }

    @Test
    void displayName_withoutDisplayName_throwsForbidden() {
        Jwt jwt = token(claims -> claims.put("name", "Ada Lovelace"));

        assertThatThrownBy(() -> tokenClaims.displayName(jwt))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId " + keycloakId + " is missing a display name in the access token.");
    }

    private Jwt token(Consumer<Map<String, Object>> claims) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(keycloakId.toString())
                .claims(claims)
                .build();
    }
}
