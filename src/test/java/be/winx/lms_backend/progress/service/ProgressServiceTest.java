package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupOverview;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CodelabProgressRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock
    private CodelabProgressRepository codelabProgressRepository;

    @Mock
    private CodelabService codelabService;

    @Mock
    private CourseAccessService courseAccessService;

    @Mock
    private UserService userService;

    @Mock
    private ClassGroupService classGroupService;

    @InjectMocks
    private ProgressService progressService;

    @Test
    void updateStatus_whenCodelabNotAccessibleThroughCourse_savesNothing() {
        UUID courseId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        User student = new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT);
        when(userService.getCurrentUser()).thenReturn(student);
        when(codelabService.getCodelabByIdForCourse(courseId, codelabId))
                .thenThrow(NotFoundException.codelabNotFound(codelabId));

        assertThatThrownBy(() -> progressService.updateStatus(courseId, codelabId, ProgressStatus.DONE))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(codelabProgressRepository);
    }

    @Test
    void getMyCourseProgress_whenCourseNotVisible_queriesNoProgress() {
        UUID courseId = UUID.randomUUID();
        when(courseAccessService.getVisibleCourse(courseId))
                .thenThrow(new ForbiddenException("Not allowed to view course."));

        assertThatThrownBy(() -> progressService.getMyCourseProgress(courseId))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(codelabProgressRepository);
    }

    private static User userWithId(String name, Role role) {
        User user = new User(UUID.randomUUID(), name, name.toLowerCase() + "@test.test", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    @Test
    void getClassProgress_whenNotACoachOfTheClass_throwsForbiddenException() {
        UUID classGroupId = UUID.randomUUID();
        when(userService.getCurrentUser()).thenReturn(userWithId("Other", Role.COACH));
        when(classGroupService.getClassGroupById(classGroupId))
                .thenReturn(new ClassGroup("JAVA", userWithId("Coach", Role.COACH)));

        assertThatThrownBy(() -> progressService.getClassProgress(classGroupId))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(codelabProgressRepository);
    }

    @Test
    void getClassProgress_whenTheClassHasNoCourse_givesEveryStudentZeroOfZero() {
        UUID classGroupId = UUID.randomUUID();
        User coach = userWithId("Coach", Role.COACH);
        User student = userWithId("Student", Role.STUDENT);
        when(userService.getCurrentUser()).thenReturn(coach);
        when(classGroupService.getClassGroupById(classGroupId)).thenReturn(new ClassGroup("JAVA", coach));
        when(classGroupService.getClassGroupOverview(classGroupId))
                .thenReturn(new ClassGroupOverview(classGroupId, "JAVA", List.of(coach), List.of(student)));

        assertThat(progressService.getClassProgress(classGroupId))
                .containsExactly(new StudentProgress(student, 0, 0));

        verifyNoInteractions(codelabProgressRepository);
    }
}
