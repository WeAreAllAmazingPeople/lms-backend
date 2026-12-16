package be.winx.lms_backend.user.api;

import be.winx.lms_backend.user.api.dto.UserDto;
import be.winx.lms_backend.user.domain.request.UpdateUserRequest;
import be.winx.lms_backend.user.service.ProvisionResult;
import be.winx.lms_backend.user.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/**
 * REST endpoints for users. Translates HTTP to Java and back (validation, status codes, DTOs):
 * who may do what, and who the caller is, is decided in {@link UserService}.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @PostMapping(path = "/me", produces = "application/json")
    public ResponseEntity<UserDto> provisionCurrentUser() {
        log.info("POST /api/users/me called");

        ProvisionResult result = userService.provisionCurrentUser();
        UserDto body = userMapper.toDto(result.user());

        if (result.created()) {
            return ResponseEntity.created(URI.create("/api/users/me")).body(body);
        }
        return ResponseEntity.ok(body);
    }

    @GetMapping(path = "/me", produces = "application/json")
    public UserDto getCurrentUser() {
        log.info("GET /api/users/me called");

        return userMapper.toDto(userService.getCurrentUser());
    }

    @PutMapping(path = "/me", produces = "application/json")
    public UserDto updateCurrentUser(@Valid @RequestBody UpdateUserRequest updateUserRequest) {
        log.info("PUT /api/users/me called");

        return userMapper.toDto(userService.updateCurrentUserProfile(
                updateUserRequest.displayName(),
                updateUserRequest.email()
        ));
    }

    @GetMapping(path = "/{userId}", produces = "application/json")
    public UserDto getUser(@PathVariable UUID userId) {
        log.info("GET /api/users/{} called", userId);

        return userMapper.toDto(userService.getUserById(userId));
    }
}
