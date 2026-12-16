package be.winx.lms_backend.module.service;

import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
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
 * The guards on {@link ModuleService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, ModuleService.class})
class ModuleServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private ModuleService moduleService;

    @MockitoBean
    private ModuleRepository moduleRepository;

    @MockitoBean
    private CourseModuleRepository courseModuleRepository;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(moduleRepository, courseModuleRepository, courseService, enrollmentService);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("createModule", "STUDENT", s -> s.createModule("Streams", null)),
                denied("getModule", "STUDENT", s -> s.getModule(ID)),
                denied("renameModule", "STUDENT", s -> s.renameModule(ID, "Collections")),
                denied("getAllModules", "STUDENT", s -> s.getAllModules()),
                denied("getModulesForCourse", "ADMIN", s -> s.getModulesForCourse(ID)),
                denied("getModuleForCourse", "ADMIN", s -> s.getModuleForCourse(ID, ID)),
                denied("linkModuleToCourse", "STUDENT", s -> s.linkModuleToCourse(ID, ID)),
                denied("unlinkModuleFromCourse", "STUDENT", s -> s.unlinkModuleFromCourse(ID, ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<ModuleService> call) {
        assertDenied(moduleService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("createModule", "name", s -> s.createModule(" ", null)),
                invalid("createModule", "name", s -> s.createModule("a".repeat(256), null)),
                invalid("renameModule", "name", s -> s.renameModule(ID, "a".repeat(256)))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<ModuleService> call) {
        assertRejected(moduleService, "COACH", call, parameter);
    }

    private static Arguments denied(String method, String role, ServiceCall<ModuleService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<ModuleService> call) {
        return Arguments.of(method, parameter, call);
    }
}
