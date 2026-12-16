package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.progress.domain.CodelabProgress;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CodelabProgressRepository;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * The progress of students on codelabs (PRO-1 to PRO-4, see docs/domain-rules.md §6).
 * Only students have progress. A user with both the coach and the student role in Keycloak
 * is a coach (see TokenClaims.role), so the role checks exclude coaches explicitly.
 */
@Service
@Transactional(readOnly = true)
public class ProgressService {

    private static final Logger log = LoggerFactory.getLogger(ProgressService.class);

    private final CodelabProgressRepository codelabProgressRepository;
    private final CodelabService codelabService;
    private final CourseAccessService courseAccessService;
    private final UserService userService;

    public ProgressService(CodelabProgressRepository codelabProgressRepository,
                           CodelabService codelabService,
                           CourseAccessService courseAccessService,
                           UserService userService) {
        this.codelabProgressRepository = codelabProgressRepository;
        this.codelabService = codelabService;
        this.courseAccessService = courseAccessService;
        this.userService = userService;
    }

    /**
     * Sets the status of the calling student for a codelab of a course of one of their classes.
     * The course is only used to check access: the status itself belongs to the codelab, so it
     * shows in every course that uses this codelab.
     */
    @Transactional
    @PreAuthorize("hasRole('STUDENT') and !hasRole('COACH')")
    public CodelabProgress updateStatus(UUID userKeycloakId, UUID courseId, UUID codelabId, ProgressStatus status) {
        log.info("updateStatus called by keycloakId={} for courseId={} and codelabId={}", userKeycloakId, courseId, codelabId);

        User student = userService.getUserByKeycloakId(userKeycloakId);
        Codelab codelab = codelabService.getCodelabByIdForCourse(userKeycloakId, courseId, codelabId);

        Optional<CodelabProgress> existing = codelabProgressRepository.findByStudentIdAndCodelabId(student.getId(), codelabId);
        CodelabProgress progress;
        if (existing.isPresent()) {
            progress = existing.get();
            progress.changeStatus(status);
        } else {
            progress = codelabProgressRepository.save(new CodelabProgress(student, codelab, status));
        }

        log.info("Progress {} set to {}", progress.getId(), status);
        return progress;
    }

    /**
     * The calling student's progress on a course of one of their classes, on every level.
     */
    @PreAuthorize("hasRole('STUDENT') and !hasRole('COACH')")
    public CourseProgress getMyCourseProgress(UUID userKeycloakId, UUID courseId) {
        log.info("getMyCourseProgress called by keycloakId={} for courseId={}", userKeycloakId, courseId);

        courseAccessService.getVisibleCourse(userKeycloakId, courseId);
        User student = userService.getUserByKeycloakId(userKeycloakId);

        return CourseProgress.from(codelabProgressRepository.findCourseProgressRows(courseId, student.getId()));
    }
}
