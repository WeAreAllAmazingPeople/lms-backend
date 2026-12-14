package be.winx.lms_backend.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SCHEME_NAME = "keycloak";

    @Bean
    public OpenAPI openAPI(@Value("${keycloak.realm-url}") String realmUrl) {
        String oidc = realmUrl + "/protocol/openid-connect";

        return new OpenAPI()
                .info(new Info().title("Winxclub LMS API"))
                .components(new Components()
                        .addSecuritySchemes(SCHEME_NAME, new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .description("Login through Keycloak")
                                .flows(new OAuthFlows()
                                        .authorizationCode(new OAuthFlow()
                                                .authorizationUrl(oidc + "/auth")
                                                .tokenUrl(oidc + "/token")
                                                .refreshUrl(oidc + "/token")
                                                .scopes(new Scopes())))))
                .addSecurityItem(new SecurityRequirement().addList(SCHEME_NAME));
    }
}
