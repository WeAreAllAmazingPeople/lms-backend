package be.winx.lms_backend.user.mcp;

import be.winx.lms_backend.user.api.TokenClaims;
import be.winx.lms_backend.user.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.handler.MappedInterceptor;

/**
 * Applies {@link McpUserProvisioningInterceptor} to the MCP endpoint.
 * <p>
 * Spring MVC picks up {@link MappedInterceptor} beans in every handler mapping, including the router-function
 * mapping Spring AI uses for {@code /mcp}. Being a plain {@code @Configuration} (no {@code WebMvcConfigurer}),
 * this class is skipped by {@code @WebMvcTest} slices, so controller tests need no extra mocks.
 */
@Configuration
public class McpWebConfig {

    @Bean
    MappedInterceptor mcpUserProvisioningInterceptor(UserService userService, TokenClaims tokenClaims) {
        return new MappedInterceptor(new String[]{"/mcp"}, new McpUserProvisioningInterceptor(userService, tokenClaims));
    }
}
