package be.winx.lms_backend.codelab.service;

import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import org.junit.jupiter.api.AfterEach;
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
 * The guards on {@link CodelabService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, CodelabService.class})
class CodelabServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private CodelabService codelabService;

    @MockitoBean
    private CodelabRepository codelabRepository;

    @MockitoBean
    private SubmoduleCodelabRepository submoduleCodelabRepository;

    @MockitoBean
    private SubmoduleService submoduleService;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(codelabRepository, submoduleCodelabRepository, submoduleService, courseService, enrollmentService);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("createCodelab", "STUDENT", s -> s.createCodelab("Streams", "Learn streams.", null, null)),
                denied("linkCodelabToSubmodule", "STUDENT", s -> s.linkCodelabToSubmodule(ID, ID)),
                denied("getCodelab", "STUDENT", s -> s.getCodelab(ID)),
                denied("getAllCodelabs", "STUDENT", s -> s.getAllCodelabs()),
                denied("getCodelabsForSubmodule", "STUDENT", s -> s.getCodelabsForSubmodule(ID)),
                denied("getCodelabsForCourseSubmodule", "ADMIN", s -> s.getCodelabsForCourseSubmodule(ID, ID)),
                denied("getCodelabsForCourse", "ADMIN", s -> s.getCodelabsForCourse(ID)),
                denied("unlinkCodelabFromSubmodule", "STUDENT", s -> s.unlinkCodelabFromSubmodule(ID, ID)),
                denied("updateCodelab", "STUDENT", s -> s.updateCodelab(ID, "Streams", "Learn streams.", null)),
                denied("getCodelabByIdForCourse", "ADMIN", s -> s.getCodelabByIdForCourse(ID, ID)),
                denied("getCodelabOfClass", "ADMIN", s -> s.getCodelabOfClass(ID, ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<CodelabService> call) {
        assertDenied(codelabService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("createCodelab", "name", s -> s.createCodelab(" ", "Learn streams.", null, null)),
                invalid("createCodelab", "description", s -> s.createCodelab("Streams", "", null, null)),
                invalid("createCodelab", "name", s -> s.createCodelab("a".repeat(256), "Learn streams.", null, null)),
                invalid("createCodelab", "description", s -> s.createCodelab("Streams", "a".repeat(1001), null, null)),
                invalid("createCodelab", "url", s -> s.createCodelab("Streams", "Learn streams.", "a".repeat(256), null)),
                invalid("updateCodelab", "name", s -> s.updateCodelab(ID, "a".repeat(256), "Learn streams.", null)),
                invalid("updateCodelab", "description", s -> s.updateCodelab(ID, "Streams", "a".repeat(1001), null)),
                invalid("updateCodelab", "url", s -> s.updateCodelab(ID, "Streams", "Learn streams.", "a".repeat(256)))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<CodelabService> call) {
        assertRejected(codelabService, "COACH", call, parameter);
    }

    private static Arguments denied(String method, String role, ServiceCall<CodelabService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<CodelabService> call) {
        return Arguments.of(method, parameter, call);
    }
}
