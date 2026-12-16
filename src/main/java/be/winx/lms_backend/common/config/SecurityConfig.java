package be.winx.lms_backend.common.config;

import be.winx.lms_backend.common.security.CurrentUserMdcFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Who may reach the application at all: every endpoint except the docs and the health check needs a valid
 * Keycloak access token. <b>What</b> a user may do is decided on the service methods ({@code @PreAuthorize}, see
 * {@code common.security}), because REST controllers and MCP tools both call the services.
 */
@Configuration
// proxyTargetClass: services are plain classes without interfaces, so always proxy the class itself.
@EnableMethodSecurity(proxyTargetClass = true)
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,
                                    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri)
            throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterAfter(new CurrentUserMdcFilter(), BearerTokenAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/openapi/**", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health", "/api/health").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(converter()))
                        // RFC 9728, used by MCP clients to find out where to log in. Spring Security already serves
                        // /.well-known/oauth-protected-resource (before authentication) and points to it from the
                        // WWW-Authenticate header of every 401; we only add our Keycloak realm as the authorization
                        // server. No mTLS-bound tokens: Keycloak issues plain bearer tokens.
                        .protectedResourceMetadata(m -> m.protectedResourceMetadataCustomizer(metadata -> metadata
                                .authorizationServer(issuerUri)
                                .tlsClientCertificateBoundAccessTokens(false))));
        return http.build();
    }

    private JwtAuthenticationConverter converter() {
        JwtAuthenticationConverter c = new JwtAuthenticationConverter();
        c.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null
                    || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
                return List.of();
            }

            return roles.stream()
                    .map(Object::toString)
                    .map(r -> new SimpleGrantedAuthority("ROLE_" + r.toUpperCase(Locale.ROOT)))
                    .collect(Collectors.toList());
        });
        return c;
    }

    /**
     * @param allowedOrigins    browser origins of the frontend, such as the GitHub Pages origin in PROD.
     * @param mcpAllowedOrigins browser origins that may call the MCP endpoint, such as MCP Inspector
     *                          ({@code http://localhost:6274}) during development. Empty by default:
     *                          AI hosts call the endpoint server-side and need no CORS.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") String[] allowedOrigins,
            @Value("${app.cors.mcp-allowed-origins:}") String[] mcpAllowedOrigins) {
        CorsConfiguration mcp = new CorsConfiguration();
        mcp.setAllowedOrigins(Arrays.stream(mcpAllowedOrigins).filter(origin -> !origin.isBlank()).toList());
        mcp.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        mcp.setAllowedHeaders(List.of("*"));
        // A browser client must read the 401's WWW-Authenticate header to discover the login flow.
        mcp.setExposedHeaders(List.of(HttpHeaders.WWW_AUTHENTICATE));

        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(Arrays.stream(allowedOrigins).filter(origin -> !origin.isBlank()).toList());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));

        // The first matching pattern wins, so the MCP paths must be registered before "/**".
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/mcp", mcp);
        source.registerCorsConfiguration("/.well-known/**", mcp);
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }

}