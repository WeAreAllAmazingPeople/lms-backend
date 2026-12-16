package be.winx.lms_backend.enrollment.mcp;

import be.winx.lms_backend.class_group.api.ClassGroupMapper;
import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.enrollment.api.EnrollmentDto;
import be.winx.lms_backend.enrollment.api.EnrollmentMapper;
import be.winx.lms_backend.enrollment.domain.Enrollment;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * The enrollment tool only passes the class on to {@link EnrollmentService} and maps the result.
 * Who may enroll is tested in EnrollmentServiceGuardsTest and EnrollmentServiceTest.
 */
@ExtendWith(MockitoExtension.class)
class EnrollmentToolsTest {

    @Mock
    private EnrollmentService enrollmentService;

    @Test
    void enrollInClassGroup_enrollsTheCallerAndReturnsTheClass() {
        UUID classGroupId = UUID.randomUUID();
        User coach = new User(UUID.randomUUID(), "Coach", "coach@test.test", Role.COACH);
        User student = new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT);
        when(enrollmentService.enroll(classGroupId))
                .thenReturn(new Enrollment(student, new ClassGroup("JAVA_2026_09", coach)));
        EnrollmentTools enrollmentTools =
                new EnrollmentTools(enrollmentService, new EnrollmentMapper(new ClassGroupMapper()));

        EnrollmentDto enrollment = enrollmentTools.enrollInClassGroup(classGroupId);

        assertThat(enrollment.classGroup().name()).isEqualTo("JAVA_2026_09");
    }
}
