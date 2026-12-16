package be.winx.lms_backend.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Puts the caller's Keycloak id in the logging context (MDC), so every log line of a request shows who made it,
 * through REST and MCP alike, without passing the id around (see {@code logging.pattern.correlation}).
 * Only the id is logged, never a name or email address.
 * <p>
 * Registered in {@code SecurityConfig} right after token authentication. Deliberately not a {@code @Component}:
 * Spring Boot would then also register it as a plain servlet filter, outside the security chain.
 */
public class CurrentUserMdcFilter extends OncePerRequestFilter {

    public static final String MDC_KEY = "keycloakId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            chain.doFilter(request, response);
            return;
        }
        MDC.put(MDC_KEY, authentication.getName());
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
