package be.winx.lms_backend.user.mcp;

import be.winx.lms_backend.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Makes sure every MCP caller has a {@code users} row, the same get-or-create as {@code POST /api/users/me}.
 * <p>
 * The web app provisions a user when they first open it, but someone who only uses an AI assistant never calls
 * that endpoint, and most services would answer 404 for them. Doing it here, once per request, means no tool
 * can forget it. Runs after Spring Security, so the token is already validated; a token without the required
 * claims throws a {@code ForbiddenException}, which {@code GlobalExceptionHandler} turns into a 403.
 * <p>
 * Deliberately not a {@code @Component}: {@code @WebMvcTest} slices load every interceptor bean, and this one
 * needs {@link UserService}. {@link McpWebConfig} registers it instead.
 */
public class McpUserProvisioningInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(McpUserProvisioningInterceptor.class);

    private final UserService userService;

    public McpUserProvisioningInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(request.getUserPrincipal() instanceof JwtAuthenticationToken)) {
            return true;
        }
        log.info("MCP request received");

        userService.provisionCurrentUser();
        return true;
    }
}
