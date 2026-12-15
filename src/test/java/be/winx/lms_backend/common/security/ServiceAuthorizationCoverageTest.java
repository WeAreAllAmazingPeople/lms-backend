package be.winx.lms_backend.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.MergedAnnotations;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every public method of every {@code @Service} must say who may call it. REST controllers and MCP tools both call
 * services, so the service is the one place where access is decided; a method without a rule would be open to
 * every caller, including any MCP tool added later.
 * <p>
 * A rule is {@code @PreAuthorize}, directly or through one of the meta-annotations in this package
 * ({@link CoachOnly}, {@link StudentOnly}, {@link CoachOrStudent}, {@link AuthenticatedUser}), on the method or on
 * its class. Which role each method allows is tested per service in the {@code *ServiceGuardsTest} classes.
 */
class ServiceAuthorizationCoverageTest {

    private static final String BASE_PACKAGE = "be.winx.lms_backend";

    @Test
    void everyPublicServiceMethod_hasAnAuthorizationRule() {
        List<Class<?>> services = services();
        List<String> unguarded = services.stream()
                .filter(service -> !hasRule(service))
                .flatMap(ServiceAuthorizationCoverageTest::publicMethods)
                .filter(method -> !hasRule(method))
                .map(method -> method.getDeclaringClass().getSimpleName() + "." + method.getName())
                .toList();

        assertThat(services).as("services found under " + BASE_PACKAGE).isNotEmpty();
        assertThat(unguarded)
                .as("public service methods without @PreAuthorize (use one of the common/security annotations)")
                .isEmpty();
    }

    private static List<Class<?>> services() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Service.class));
        return scanner.findCandidateComponents(BASE_PACKAGE).stream()
                .map(BeanDefinition::getBeanClassName)
                .<Class<?>>map(name -> ClassUtils.resolveClassName(name, ServiceAuthorizationCoverageTest.class.getClassLoader()))
                .toList();
    }

    private static Stream<Method> publicMethods(Class<?> service) {
        return Arrays.stream(service.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .filter(method -> !Modifier.isStatic(method.getModifiers()))
                .filter(method -> !method.isSynthetic() && !method.isBridge());
    }

    private static boolean hasRule(Class<?> type) {
        return MergedAnnotations.from(type).isPresent(PreAuthorize.class);
    }

    private static boolean hasRule(Method method) {
        return MergedAnnotations.from(method).isPresent(PreAuthorize.class);
    }
}
