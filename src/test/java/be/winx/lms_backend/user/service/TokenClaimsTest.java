package be.winx.lms_backend.user.service;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.security.CurrentUser;
import be.winx.lms_backend.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenClaimsTest {

    private final CurrentUser currentUser = mock(CurrentUser.class);
    private final TokenClaims tokenClaims = new TokenClaims(currentUser);
    private final UUID keycloakId = UUID.randomUUID();

    @Test
    void role_withCoachAndStudentRole_returnsCoach() {
        callerHasToken(claims -> claims.put("realm_access", Map.of("roles", List.of("coach", "student"))));

        assertThat(tokenClaims.role()).isEqualTo(Role.COACH);
    }

    @Test
    void role_withoutRealmAccess_throwsForbidden() {
        callerHasToken(claims -> { });

        assertThatThrownBy(tokenClaims::role)
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId " + keycloakId + " is missing fields in the access token.");
    }

    @Test
    void role_withoutLmsRole_throwsForbidden() {
        callerHasToken(claims -> claims.put("realm_access", Map.of("roles", List.of("invalid"))));

        assertThatThrownBy(tokenClaims::role)
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId " + keycloakId + " is missing valid role.");
    }

    @Test
    void displayName_usesDisplayNameClaimNotName() {
        callerHasToken(claims -> {
            claims.put("display_name", " Ada ");
            claims.put("name", "Ada Lovelace");
        });

        assertThat(tokenClaims.displayName()).isEqualTo("Ada");
    }

    @Test
    void displayName_withoutDisplayName_throwsForbidden() {
        callerHasToken(claims -> claims.put("name", "Ada Lovelace"));

        assertThatThrownBy(tokenClaims::displayName)
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId " + keycloakId + " is missing a display name in the access token.");
    }

    private void callerHasToken(Consumer<Map<String, Object>> claims) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(keycloakId.toString())
                .claims(claims)
                .build();
        when(currentUser.jwt()).thenReturn(jwt);
    }
}
