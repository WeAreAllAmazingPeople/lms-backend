package be.winx.lms_backend.enrollment.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private ClassGroupService classGroupService;

    @Mock
    private UserService userService;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void enroll_whenUserDoesNotExist_throwsNotFoundException() {
        UUID unknownUserKeycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(unknownUserKeycloakId))
                .thenThrow(NotFoundException.userNotFoundByKeycloakId(unknownUserKeycloakId));

        assertThatThrownBy(() -> enrollmentService.enroll(unknownUserKeycloakId, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User with keycloakId " + unknownUserKeycloakId + " not found.");

        verifyNoInteractions(classGroupService);
        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void enroll_whenClassGroupDoesNotExist_throwsNotFoundException() {
        UUID userKeycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(userKeycloakId))
                .thenReturn(new User(userKeycloakId, "test", "test@test.test", Role.STUDENT));
        UUID unknownClassGroupId = UUID.randomUUID();
        when(classGroupService.getClassGroupById(unknownClassGroupId))
                .thenThrow(NotFoundException.classGroupNotFound(unknownClassGroupId));

        assertThatThrownBy(() -> enrollmentService.enroll(userKeycloakId, unknownClassGroupId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("ClassGroup with Id " + unknownClassGroupId + " not found.");

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void enroll_whenUserIsNotStudent_throwsForbiddenException() {
        UUID userKeycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(userKeycloakId))
                .thenReturn(new User(userKeycloakId, "test", "test@test.test", Role.COACH));

        assertThatThrownBy(() -> enrollmentService.enroll(userKeycloakId, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId=" + userKeycloakId + " is not allowed to enroll for a class group.");

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void enroll_whenStudentIsAlreadyEnrolled_throwsConflictException() {
        UUID userKeycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(userKeycloakId))
                .thenReturn(new User(userKeycloakId, "test", "test@test.test", Role.STUDENT));
        UUID classGroupId = UUID.randomUUID();
        when(classGroupService.getClassGroupById(classGroupId))
                .thenReturn(new ClassGroup("JAVAFIN_2026_09", new User(UUID.randomUUID(), "testCoach", "coach@test.test", Role.COACH)));
        when(enrollmentRepository.existsByStudentIdAndClassGroupId(any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> enrollmentService.enroll(userKeycloakId, classGroupId))
                .isInstanceOf(ConflictException.class)
                .hasMessage("You are already enrolled in classGroup with id=" + classGroupId +".");

        verifyNoMoreInteractions(enrollmentRepository);
    }

    @Test
    void assertCanViewCourse_asCoach_isAllowedWithoutQuery() {
        UUID keycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId))
                .thenReturn(new User(keycloakId, "test", "test@test.test", Role.COACH));

        assertThatCode(() -> enrollmentService.assertCanViewCourse(keycloakId, UUID.randomUUID()))
                .doesNotThrowAnyException();

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void assertCanViewCourse_asStudentNotInAClassOfTheCourse_throwsForbiddenException() {
        UUID keycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId))
                .thenReturn(new User(keycloakId, "test", "test@test.test", Role.STUDENT));
        when(enrollmentRepository.existsByStudentIdAndClassGroupCourseId(any(), eq(courseId))).thenReturn(false);

        assertThatThrownBy(() -> enrollmentService.assertCanViewCourse(keycloakId, courseId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void assertCanViewCourse_asAdmin_throwsForbiddenException() {
        UUID keycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId))
                .thenReturn(new User(keycloakId, "test", "test@test.test", Role.ADMIN));

        assertThatThrownBy(() -> enrollmentService.assertCanViewCourse(keycloakId, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void assertCanAccessClassGroup_asCoach_isAllowedWithoutQuery() {
        UUID keycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId))
                .thenReturn(new User(keycloakId, "test", "test@test.test", Role.COACH));

        assertThatCode(() -> enrollmentService.assertCanAccessClassGroup(keycloakId, UUID.randomUUID()))
                .doesNotThrowAnyException();

        verifyNoInteractions(enrollmentRepository);
    }

    @Test
    void assertCanAccessClassGroup_asStudentNotInTheClass_throwsForbiddenException() {
        UUID keycloakId = UUID.randomUUID();
        UUID classGroupId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId))
                .thenReturn(new User(keycloakId, "test", "test@test.test", Role.STUDENT));
        when(enrollmentRepository.existsByStudentIdAndClassGroupId(any(), eq(classGroupId))).thenReturn(false);

        assertThatThrownBy(() -> enrollmentService.assertCanAccessClassGroup(keycloakId, classGroupId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void assertCanAccessClassGroup_asAdmin_throwsForbiddenException() {
        UUID keycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(keycloakId))
                .thenReturn(new User(keycloakId, "test", "test@test.test", Role.ADMIN));

        assertThatThrownBy(() -> enrollmentService.assertCanAccessClassGroup(keycloakId, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(enrollmentRepository);
    }
}
