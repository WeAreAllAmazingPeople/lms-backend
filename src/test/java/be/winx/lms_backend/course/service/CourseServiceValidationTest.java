package be.winx.lms_backend.course.service;

import be.winx.lms_backend.course.repository.CourseRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The course name rules on {@link CourseService}. They are parameter constraints, checked by the proxy that
 * {@link MethodValidationPostProcessor} puts around the service (Spring Boot registers it automatically).
 * A plain Mockito test has no proxy, so this test starts a tiny Spring context: only the service, method
 * validation and a mocked repository. Method security is left out on purpose: roles are tested in
 * {@link CourseServiceAuthorizationTest}.
 */
@SpringJUnitConfig(CourseServiceValidationTest.Config.class)
class CourseServiceValidationTest {

    @Configuration
    @Import(CourseService.class)
    static class Config {

        @Bean
        static MethodValidationPostProcessor methodValidationPostProcessor() {
            return new MethodValidationPostProcessor();
        }
    }

    @Autowired
    private CourseService courseService;

    @MockitoBean
    private CourseRepository courseRepository;

    @Test
    void createCourse_withBlankName_isRejected() {
        assertThatThrownBy(() -> courseService.createCourse("   "))
                .isInstanceOfSatisfying(ConstraintViolationException.class, e -> assertThatViolationIsOn(e, "name"));

        verifyNoInteractions(courseRepository);
    }

    @Test
    void renameCourse_withNameLongerThan255Characters_isRejected() {
        assertThatThrownBy(() -> courseService.renameCourse(UUID.randomUUID(), "a".repeat(256)))
                .isInstanceOfSatisfying(ConstraintViolationException.class, e -> assertThatViolationIsOn(e, "name"));

        verifyNoInteractions(courseRepository);
    }

    private static void assertThatViolationIsOn(ConstraintViolationException exception, String parameter) {
        assertThat(exception.getConstraintViolations())
                .singleElement()
                .extracting(ConstraintViolation::getPropertyPath)
                .asString()
                .endsWith("." + parameter);
    }
}
