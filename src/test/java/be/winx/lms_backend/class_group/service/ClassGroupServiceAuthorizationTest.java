package be.winx.lms_backend.class_group.service;

import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.service.UserService;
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
 * Who may call which {@link ClassGroupService} method. These checks are {@code @PreAuthorize} annotations,
 * which only work through the proxy Spring puts around the service. A plain Mockito test has no proxy,
 * so this test starts a tiny Spring context: only the service, method security and a mocked repository.
 * <p>
 * {@code @WithMockUser(roles = "STUDENT")} puts a user with authority {@code ROLE_STUDENT} in the security
 * context, just like the real token converter in {@code SecurityConfig} does for a Keycloak token.
 */
@SpringJUnitConfig(ClassGroupServiceAuthorizationTest.Config.class)
public class ClassGroupServiceAuthorizationTest {

    @Configuration
    @EnableMethodSecurity
    @Import(ClassGroupService.class)
    static class Config {
    }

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

    @Test
    @WithMockUser(roles = {"STUDENT", "ADMIN"})
    void createClassGroup_notAsCoach_isDenied() {
        assertThatThrownBy(() -> classGroupService.createClassGroup(UUID.randomUUID(), new CreateClassGroupRequest("JAVAFIN_2026_09")))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(classGroupRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(userService);
        verifyNoInteractions(courseService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getClassGroupById_asAdmin_isDenied() {
        assertThatThrownBy(() -> classGroupService.getClassGroupById(UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(classGroupRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(userService);
        verifyNoInteractions(courseService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllClassGroups_asAdmin_isDenied() {
        assertThatThrownBy(() -> classGroupService.getAllClassGroups())
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(classGroupRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(userService);
        verifyNoInteractions(courseService);
    }

    @Test
    @WithMockUser(roles = {"ADMIN", "COACH"})
    void getMyClassGroups_notAsStudent_isDenied() {
        assertThatThrownBy(() -> classGroupService.getMyClassGroups(UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(classGroupRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(userService);
        verifyNoInteractions(courseService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getClassGroupOverview_asAdmin_isDenied() {
        assertThatThrownBy(() -> classGroupService.getClassGroupOverview(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(classGroupRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(userService);
        verifyNoInteractions(courseService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getClassGroupsForCourse_asAdmin_isDenied() {
        assertThatThrownBy(() -> classGroupService.getClassGroupsForCourse(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(classGroupRepository);
        verifyNoInteractions(enrollmentRepository);
        verifyNoInteractions(userService);
        verifyNoInteractions(courseService);
    }
}
