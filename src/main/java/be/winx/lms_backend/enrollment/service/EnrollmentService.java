package be.winx.lms_backend.enrollment.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.common.security.StudentOnly;
import be.winx.lms_backend.enrollment.domain.Enrollment;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class EnrollmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentService.class);

    private final EnrollmentRepository enrollmentRepository;
    private final ClassGroupService classGroupService;
    private final UserService userService;

    public EnrollmentService(EnrollmentRepository enrollmentRepository, ClassGroupService classGroupService, UserService userService) {
        this.enrollmentRepository = enrollmentRepository;
        this.classGroupService = classGroupService;
        this.userService = userService;
    }

    /** Enrolls the caller, a student, in a class. */
    @Transactional
    @StudentOnly
    public Enrollment enroll(UUID classGroupId) {
        log.info("enroll called for classGroupId={}", classGroupId);

        User student = userService.getCurrentUser();

        if (!student.hasRole(Role.STUDENT)) {
            throw new ForbiddenException("User with keycloakId=" + student.getKeycloakId() + " is not allowed to enroll for a class group.");
        }

        ClassGroup classGroup = classGroupService.getClassGroupById(classGroupId);

        if (enrollmentRepository.existsByStudentIdAndClassGroupId(student.getId(), classGroup.getId())) {
            throw new ConflictException("You are already enrolled in classGroup with id=" + classGroupId +".");
        }

        Enrollment createdEnrollment = enrollmentRepository.save(new Enrollment(student, classGroup));

        log.info("New Enrollment {} created", createdEnrollment.getId());

        return createdEnrollment;
    }

    /**
     * Coaches can view every course; students only the courses of the classes they are enrolled in.
     *
     * @throws ForbiddenException when the caller may not view the course
     */
    @CoachOrStudent
    public void assertCanViewCourse(UUID courseId) {
        log.info("assertCanViewCourse called for courseId={}", courseId);

        User user = userService.getCurrentUser();

        boolean allowed = switch (user.getRole()) {
            case COACH -> true;
            case STUDENT -> enrollmentRepository.existsByStudentIdAndClassGroupCourseId(user.getId(), courseId);
            case ADMIN -> false;
        };

        if (!allowed) {
            throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId()
                    + " is not allowed to view course with id=" + courseId + ".");
        }
    }

    /**
     * Coaches can access every class; students only the classes they are enrolled in.
     *
     * @throws ForbiddenException when the caller may not access the class
     */
    @CoachOrStudent
    public void assertCanAccessClassGroup(UUID classGroupId) {
        log.info("assertCanAccessClassGroup called for classGroupId={}", classGroupId);

        User user = userService.getCurrentUser();

        boolean allowed = switch (user.getRole()) {
            case COACH -> true;
            case STUDENT -> enrollmentRepository.existsByStudentIdAndClassGroupId(user.getId(), classGroupId);
            case ADMIN -> false;
        };

        if (!allowed) {
            throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId()
                    + " is not allowed to access class with id=" + classGroupId + ".");
        }
    }
}