package be.winx.lms_backend.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

/**
 * The smallest Spring context in which a service's guards work: method security ({@code @PreAuthorize}) and
 * method validation ({@code @Validated} parameter constraints). Both only work through the proxy Spring puts
 * around the bean, so a plain Mockito test cannot test them.
 * <p>
 * Use it with the service under test and mocks for its dependencies:
 * {@code @SpringJUnitConfig({ServiceGuardsTestConfig.class, CourseService.class})} plus {@code @MockitoBean}s.
 */
@Configuration
@EnableMethodSecurity
public class ServiceGuardsTestConfig {

    @Bean
    static MethodValidationPostProcessor methodValidationPostProcessor() {
        return new MethodValidationPostProcessor();
    }
}
