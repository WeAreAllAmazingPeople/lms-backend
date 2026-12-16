package be.winx.lms_backend.enrollment.service;

import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.service.UserService;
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
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The guards on {@link EnrollmentService}: who may call each method.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, EnrollmentService.class})
class EnrollmentServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private EnrollmentService enrollmentService;

    @MockitoBean
    private EnrollmentRepository enrollmentRepository;

    @MockitoBean
    private ClassGroupService classGroupService;

    @MockitoBean
    private UserService userService;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(enrollmentRepository, classGroupService, userService);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("enroll", "COACH", s -> s.enroll(ID)),
                denied("enroll", "ADMIN", s -> s.enroll(ID)),
                denied("assertCanViewCourse", "ADMIN", s -> s.assertCanViewCourse(ID)),
                denied("assertCanAccessClassGroup", "ADMIN", s -> s.assertCanAccessClassGroup(ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<EnrollmentService> call) {
        assertDenied(enrollmentService, role, call);
    }

    private static Arguments denied(String method, String role, ServiceCall<EnrollmentService> call) {
        return Arguments.of(method, role, call);
    }
}
