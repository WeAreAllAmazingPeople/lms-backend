package be.winx.lms_backend.user.api;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.user.api.dto.UserDto;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.request.UpdateUserRequest;
import be.winx.lms_backend.user.service.ProvisionResult;
import be.winx.lms_backend.user.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private static final String DISPLAY_NAME_CLAIM = "display_name";
    private static final String EMAIL_CLAIM = "email";
    private static final String REALM_ACCESS_CLAIM = "realm_access";
    private static final String ROLES_KEY = "roles";

    private final UserService userService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    private static UUID keycloakIdOf(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    @PostMapping(path = "/me", produces = "application/json")
    public ResponseEntity<UserDto> provisionCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        log.info("POST /api/users/me called by keycloakId={}", jwt.getSubject());

        Role role = roleOf(jwt);
        ProvisionResult result = userService.provisionUser(
                keycloakIdOf(jwt),
                displayNameOf(jwt),
                jwt.getClaimAsString(EMAIL_CLAIM),
                role
        );
        UserDto body = userMapper.toDto(result.user());

        if (result.created()) {
            return ResponseEntity.created(URI.create("/api/users/me")).body(body);
        }
        return ResponseEntity.ok(body);
    }


    private static String displayNameOf(Jwt jwt) {
        String displayName = jwt.getClaimAsString(DISPLAY_NAME_CLAIM);
        if (!hasText(displayName)) {
            throw new ForbiddenException("User with keycloakId " + keycloakIdOf(jwt) + " is missing a display name in the access token.");
        }
        return displayName.trim();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private Role roleOf(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap(REALM_ACCESS_CLAIM);
        if (realmAccess == null
                || !(realmAccess.get(ROLES_KEY) instanceof Collection<?> roles)) {
            throw new ForbiddenException("User with keycloakId " + keycloakIdOf(jwt) + " is missing fields in the access token.");
        }

        return roles.stream()
                .map(Object::toString)
                .map(name -> name.toUpperCase(Locale.ROOT))
                .flatMap(name -> Arrays.stream(Role.values())
                        .filter(role -> role.name().equals(name)))
                .max(Comparator.naturalOrder())
                .orElseThrow(() -> new ForbiddenException("User with keycloakId " + keycloakIdOf(jwt) + " is missing valid role."));
    }

    @GetMapping(path = "/me", produces = "application/json")
    public UserDto getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        log.info("GET /api/users/me called by keycloakId={}", jwt.getSubject());

        return userMapper.toDto(userService.getUserByKeycloakId(UUID.fromString(jwt.getSubject())));
    }

    @PutMapping(path = "/me", produces = "application/json")
    public UserDto updateCurrentUser(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUserRequest updateUserRequest) {
        log.info("PUT /api/users/me called by keycloakId={}", jwt.getSubject());

        return userMapper.toDto(userService.updateProfile(
                keycloakIdOf(jwt),
                updateUserRequest.displayName(),
                updateUserRequest.email()
        ));
    }

    @GetMapping(path = "/{userId}", produces = "application/json")
    @PreAuthorize("hasRole('COACH')")
    public UserDto getUser(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID userId) {
        log.info("GET /api/users/{} called by keycloakId={}", userId, jwt.getSubject());

        return userMapper.toDto(userService.getUserById(userId));
    }
}