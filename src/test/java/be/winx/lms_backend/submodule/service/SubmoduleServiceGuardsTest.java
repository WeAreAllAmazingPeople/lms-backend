package be.winx.lms_backend.submodule.service;

import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.module.service.ModuleService;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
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
 * The guards on {@link SubmoduleService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, SubmoduleService.class})
class SubmoduleServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private SubmoduleService submoduleService;

    @MockitoBean
    private SubmoduleRepository submoduleRepository;

    @MockitoBean
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @MockitoBean
    private ModuleService moduleService;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(submoduleRepository, moduleSubmoduleRepository, moduleService, courseService, enrollmentService);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("createSubmodule", "STUDENT", s -> s.createSubmodule("Lambdas", null)),
                denied("getSubmodule", "STUDENT", s -> s.getSubmodule(ID)),
                denied("renameSubmodule", "STUDENT", s -> s.renameSubmodule(ID, "Lambdas")),
                denied("getAllSubmodules", "STUDENT", s -> s.getAllSubmodules()),
                denied("getSubmodulesForModule", "STUDENT", s -> s.getSubmodulesForModule(ID)),
                denied("getSubmodulesForCourseModule", "ADMIN", s -> s.getSubmodulesForCourseModule(ID, ID)),
                denied("getSubmodulesForCourse", "ADMIN", s -> s.getSubmodulesForCourse(ID)),
                denied("getSubmoduleForCourse", "ADMIN", s -> s.getSubmoduleForCourse(ID, ID)),
                denied("linkSubmoduleToModule", "STUDENT", s -> s.linkSubmoduleToModule(ID, ID)),
                denied("unlinkSubmoduleFromModule", "STUDENT", s -> s.unlinkSubmoduleFromModule(ID, ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<SubmoduleService> call) {
        assertDenied(submoduleService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("createSubmodule", "name", s -> s.createSubmodule("", null)),
                invalid("createSubmodule", "name", s -> s.createSubmodule("a".repeat(256), null)),
                invalid("createSubmodule", "name", s -> s.createSubmodule("", null)),
                invalid("renameSubmodule", "name", s -> s.renameSubmodule(ID, "a".repeat(256)))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<SubmoduleService> call) {
        assertRejected(submoduleService, "COACH", call, parameter);
    }

    private static Arguments denied(String method, String role, ServiceCall<SubmoduleService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<SubmoduleService> call) {
        return Arguments.of(method, parameter, call);
    }
}
