package be.winx.lms_backend.user.mcp;

import be.winx.lms_backend.user.api.UserMapper;
import be.winx.lms_backend.user.api.dto.UserDto;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * MCP tools for users: the AI-assistant counterpart of {@code UserController}.
 * <p>
 * {@code POST /api/users/me} (provisioning) has no tool: {@link McpUserProvisioningInterceptor} already does that
 * get-or-create on every MCP request. {@code GET /api/health} has none either: it is for infrastructure, not users.
 * <p>
 * Thin, like the controller: log, call {@link UserService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link UserService} decides who may do what and which arguments it
 * accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class UserTools {

    private static final Logger log = LoggerFactory.getLogger(UserTools.class);

    private final UserService userService;
    private final UserMapper userMapper;

    public UserTools(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @McpTool(name = "get_my_profile",
            title = "Get my profile",
            description = "Get the profile of the caller: the user the AI assistant acts for. Returns their user id, "
                    + "display name, email and role (COACH or STUDENT).",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public UserDto getMyProfile() {
        log.info("MCP get_my_profile called");
        return userMapper.toDto(userService.getCurrentUser());
    }

    @McpTool(name = "update_my_profile",
            title = "Update my profile",
            description = "Change the display name and email of the caller, in the LMS and in their login account. "
                    + "Both are required; pass the current value to keep one unchanged (see get_my_profile). An "
                    + "email that another user already has is refused. Returns the updated profile.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public UserDto updateMyProfile(
            @McpToolParam(description = "The new display name, at most 255 characters.", required = true)
            String displayName,
            @McpToolParam(description = "The new email address.", required = true)
            String email) {
        log.info("MCP update_my_profile called");
        return userMapper.toDto(userService.updateCurrentUserProfile(displayName, email));
    }

    @McpTool(name = "get_user",
            title = "Get a user",
            description = "Get one user by their id, e.g. the author of a post or a member of a class. Only coaches "
                    + "may do this. Returns the user's id, display name, email and role.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public UserDto getUser(
            @McpToolParam(description = "The id (UUID) of the user, as returned by get_class_group or "
                    + "get_codelab_discussion.", required = true)
            UUID userId) {
        log.info("MCP get_user called for userId={}", userId);
        return userMapper.toDto(userService.getUserById(userId));
    }
}
