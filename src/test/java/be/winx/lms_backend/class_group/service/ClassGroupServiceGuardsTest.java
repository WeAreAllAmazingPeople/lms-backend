package be.winx.lms_backend.class_group.service;

import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.course.service.CourseService;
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
import static be.winx.lms_backend.common.security.Callers.assertRejected;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The guards on {@link ClassGroupService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, ClassGroupService.class})
class ClassGroupServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private ClassGroupService classGroupService;

    @MockitoBean
    private ClassGroupRepository classGroupRepository;

    @MockitoBean
    private EnrollmentRepository enrollmentRepository;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private CodelabRepository codelabRepository;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(classGroupRepository, enrollmentRepository, userService, courseService, codelabRepository);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("createClassGroup", "STUDENT", s -> s.createClassGroup(new CreateClassGroupRequest("JAVAFIN_2026_09"))),
                denied("createClassGroup", "ADMIN", s -> s.createClassGroup(new CreateClassGroupRequest("JAVAFIN_2026_09"))),
                denied("linkCourse", "STUDENT", s -> s.linkCourse(ID, ID)),
                denied("getClassGroupById", "ADMIN", s -> s.getClassGroupById(ID)),
                denied("getAllClassGroups", "ADMIN", s -> s.getAllClassGroups()),
                denied("getMyClassGroups", "COACH", s -> s.getMyClassGroups()),
                denied("getMyClassGroups", "ADMIN", s -> s.getMyClassGroups()),
                denied("getClassGroupOverview", "ADMIN", s -> s.getClassGroupOverview(ID)),
                denied("getClassGroupsForCourse", "ADMIN", s -> s.getClassGroupsForCourse(ID)),
                denied("getClassGroupsForCodelab", "STUDENT", s -> s.getClassGroupsForCodelab(ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<ClassGroupService> call) {
        assertDenied(classGroupService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("createClassGroup", "name", s -> s.createClassGroup(new CreateClassGroupRequest("java fundamentals"))),
                invalid("linkCourse", "courseId", s -> s.linkCourse(ID, null))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<ClassGroupService> call) {
        assertRejected(classGroupService, "COACH", call, parameter);
    }

    private static Arguments denied(String method, String role, ServiceCall<ClassGroupService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<ClassGroupService> call) {
        return Arguments.of(method, parameter, call);
    }
}
