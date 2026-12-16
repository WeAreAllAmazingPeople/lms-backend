package be.winx.lms_backend.progress.service;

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

import java.util.UUID;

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

    @InjectMocks
    private ProgressService progressService;

    @Test
    void updateStatus_whenCodelabNotAccessibleThroughCourse_savesNothing() {
        UUID keycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        User student = new User(keycloakId, "Student", "student@test.test", Role.STUDENT);
        when(userService.getUserByKeycloakId(keycloakId)).thenReturn(student);
        when(codelabService.getCodelabByIdForCourse(keycloakId, courseId, codelabId))
                .thenThrow(NotFoundException.codelabNotFound(codelabId));

        assertThatThrownBy(() -> progressService.updateStatus(keycloakId, courseId, codelabId, ProgressStatus.DONE))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(codelabProgressRepository);
    }

    @Test
    void getMyCourseProgress_whenCourseNotVisible_queriesNoProgress() {
        UUID keycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        when(courseAccessService.getVisibleCourse(keycloakId, courseId))
                .thenThrow(new ForbiddenException("Not allowed to view course."));

        assertThatThrownBy(() -> progressService.getMyCourseProgress(keycloakId, courseId))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(codelabProgressRepository);
    }
}
