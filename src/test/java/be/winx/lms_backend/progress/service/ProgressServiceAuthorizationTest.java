package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CodelabProgressRepository;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;

import static be.winx.lms_backend.common.security.Callers.assertRejected;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Who may call which {@link ProgressService} method (only students have progress) and which arguments it
 * refuses. These checks are {@code @PreAuthorize} and {@code @Validated} annotations, so they need the Spring
 * proxy (see docs/testing.md).
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, ProgressService.class})
class ProgressServiceAuthorizationTest {

    @Autowired
    private ProgressService progressService;

    @MockitoBean
    private CodelabProgressRepository codelabProgressRepository;

    @MockitoBean
    private CodelabService codelabService;

    @MockitoBean
    private CourseAccessService courseAccessService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ClassGroupService classGroupService;

    @Test
    @WithMockUser(roles = "STUDENT")
    void getClassProgress_asStudent_isDenied() {
        assertThatThrownBy(() -> progressService.getClassProgress(UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(codelabProgressRepository, classGroupService, userService);
    }

    @Test
    @WithMockUser(roles = "COACH")
    void updateStatus_asCoach_isDenied() {
        assertThatThrownBy(() -> progressService.updateStatus(UUID.randomUUID(), UUID.randomUUID(), ProgressStatus.DONE))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(codelabProgressRepository, codelabService, courseAccessService, userService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateStatus_asAdmin_isDenied() {
        assertThatThrownBy(() -> progressService.updateStatus(UUID.randomUUID(), UUID.randomUUID(), ProgressStatus.DONE))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(codelabProgressRepository, codelabService, courseAccessService, userService);
    }

    @Test
    @WithMockUser(roles = {"COACH", "STUDENT"})
    void updateStatus_asCoachWithStudentRole_isDenied() {
        assertThatThrownBy(() -> progressService.updateStatus(UUID.randomUUID(), UUID.randomUUID(), ProgressStatus.DONE))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(codelabProgressRepository, codelabService, courseAccessService, userService);
    }

    @Test
    @WithMockUser(roles = "COACH")
    void getMyCourseProgress_asCoach_isDenied() {
        assertThatThrownBy(() -> progressService.getMyCourseProgress(UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(codelabProgressRepository, codelabService, courseAccessService, userService);
    }

    @Test
    @WithMockUser(roles = {"COACH", "STUDENT"})
    void getMyCourseProgress_asCoachWithStudentRole_isDenied() {
        assertThatThrownBy(() -> progressService.getMyCourseProgress(UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(codelabProgressRepository, codelabService, courseAccessService, userService);
    }

    @Test
    void updateStatus_withoutStatus_isRejected() {
        assertRejected(progressService, "STUDENT",
                s -> s.updateStatus(UUID.randomUUID(), UUID.randomUUID(), null), "status");

        verifyNoInteractions(codelabProgressRepository, codelabService, courseAccessService, userService);
    }
}
