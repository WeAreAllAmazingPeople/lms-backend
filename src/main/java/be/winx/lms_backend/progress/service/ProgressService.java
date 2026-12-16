package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.security.CoachOnly;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.progress.domain.CodelabProgress;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CodelabProgressRepository;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The progress of students on codelabs (PRO-1 to PRO-4, see docs/domain-rules.md §6).
 * Only students have progress. A user with both the coach and the student role in Keycloak
 * is a coach (see TokenClaims.role), so the role checks exclude coaches explicitly.
 */
@Service
@Validated
@Transactional(readOnly = true)
public class ProgressService {

    private static final Logger log = LoggerFactory.getLogger(ProgressService.class);

    private final CodelabProgressRepository codelabProgressRepository;
    private final CodelabService codelabService;
    private final CourseAccessService courseAccessService;
    private final UserService userService;
    private final ClassGroupService classGroupService;

    public ProgressService(CodelabProgressRepository codelabProgressRepository,
                           CodelabService codelabService,
                           CourseAccessService courseAccessService,
                           UserService userService,
                           ClassGroupService classGroupService) {
        this.codelabProgressRepository = codelabProgressRepository;
        this.codelabService = codelabService;
        this.courseAccessService = courseAccessService;
        this.userService = userService;
        this.classGroupService = classGroupService;
    }

    /**
     * Sets the status of the calling student for a codelab of a course of one of their classes.
     * The course is only used to check access: the status itself belongs to the codelab, so it
     * shows in every course that uses this codelab.
     */
    @Transactional
    @PreAuthorize("hasRole('STUDENT') and !hasRole('COACH')")
    public CodelabProgress updateStatus(UUID courseId, UUID codelabId, @NotNull ProgressStatus status) {
        log.info("updateStatus called for courseId={} and codelabId={}", courseId, codelabId);

        User student = userService.getCurrentUser();
        Codelab codelab = codelabService.getCodelabByIdForCourse(courseId, codelabId);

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
    public CourseProgress getMyCourseProgress(UUID courseId) {
        log.info("getMyCourseProgress called for courseId={}", courseId);

        courseAccessService.getVisibleCourse(courseId);
        User student = userService.getCurrentUser();

        return CourseProgress.from(codelabProgressRepository.findCourseProgressRows(courseId, student.getId()));
    }

    /**
     * The progress of every student of a class on the course of that class, sorted like the class
     * overview. Only coaches of that class may see it (docs/domain-rules.md §5). A class without a
     * course has nothing to count: every student gets 0 of 0.
     */
    @CoachOnly
    public List<StudentProgress> getClassProgress(UUID classGroupId) {
        log.info("getClassProgress called for classGroupId={}", classGroupId);

        User coach = userService.getCurrentUser();
        ClassGroup classGroup = classGroupService.getClassGroupById(classGroupId);
        if (!classGroup.hasCoach(coach)) {
            throw new ForbiddenException("User with keycloakId=" + coach.getKeycloakId()
                    + " is not a coach of classGroup with id=" + classGroupId + ".");
        }

        Course course = classGroup.getCourse();
        return classGroupService.getClassGroupOverview(classGroupId).students().stream()
                .map(student -> {
                    if (course == null) return new StudentProgress(student, 0, 0);
                    CourseProgress progress = CourseProgress.from(
                            codelabProgressRepository.findCourseProgressRows(course.getId(), student.getId()));
                    return new StudentProgress(student, progress.done(), progress.total());
                })
                .toList();
    }
}
