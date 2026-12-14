package be.winx.lms_backend.course.service;

import be.winx.lms_backend.course.repository.CourseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Who may call which {@link CourseService} method. These checks are {@code @PreAuthorize} annotations,
 * which only work through the proxy Spring puts around the service. A plain Mockito test has no proxy,
 * so this test starts a tiny Spring context: only the service, method security and a mocked repository.
 * <p>
 * {@code @WithMockUser(roles = "STUDENT")} puts a user with authority {@code ROLE_STUDENT} in the security
 * context, just like the real token converter in {@code SecurityConfig} does for a Keycloak token.
 */
@SpringJUnitConfig(CourseServiceAuthorizationTest.Config.class)
class CourseServiceAuthorizationTest {

    @Configuration
    @EnableMethodSecurity
    @Import(CourseService.class)
    static class Config {
    }

    @Autowired
    private CourseService courseService;

    @MockitoBean
    private CourseRepository courseRepository;

    @Test
    @WithMockUser(roles = "STUDENT")
    void createCourse_asStudent_isDenied() {
        assertThatThrownBy(() -> courseService.createCourse("Java Fundamentals"))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(courseRepository);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCourse_asAdmin_isDenied() {
        assertThatThrownBy(() -> courseService.createCourse("Java Fundamentals"))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(courseRepository);
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void renameCourse_asStudent_isDenied() {
        assertThatThrownBy(() -> courseService.renameCourse(UUID.randomUUID(), "Java Advanced"))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(courseRepository);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getCourses_asAdmin_isDenied() {
        assertThatThrownBy(() -> courseService.getCourses())
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(courseRepository);
    }
}
