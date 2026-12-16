package be.winx.lms_backend.course.service;

import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.course.repository.CourseRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;
import java.util.stream.Stream;

import static be.winx.lms_backend.common.security.Callers.assertDenied;
import static be.winx.lms_backend.common.security.Callers.assertRejected;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The guards on {@link CourseService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, CourseService.class})
class CourseServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private CourseService courseService;

    @MockitoBean
    private CourseRepository courseRepository;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(courseRepository);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("createCourse", "STUDENT", s -> s.createCourse("Java Fundamentals")),
                denied("createCourse", "ADMIN", s -> s.createCourse("Java Fundamentals")),
                denied("renameCourse", "STUDENT", s -> s.renameCourse(ID, "Java Advanced")),
                denied("getCourse", "ADMIN", s -> s.getCourse(ID)),
                denied("getCourses", "ADMIN", s -> s.getCourses())
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<CourseService> call) {
        assertDenied(courseService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("createCourse", "name", s -> s.createCourse("   ")),
                invalid("renameCourse", "name", s -> s.renameCourse(ID, "a".repeat(256)))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<CourseService> call) {
        assertRejected(courseService, "COACH", call, parameter);
    }

    /** A caller without the right role learns nothing about the input rules: the role check comes first. */
    @Test
    void invalidCallByWrongRole_isDeniedBeforeValidation() {
        assertDenied(courseService, "STUDENT", s -> s.createCourse("   "));
    }

    private static Arguments denied(String method, String role, ServiceCall<CourseService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<CourseService> call) {
        return Arguments.of(method, parameter, call);
    }
}
