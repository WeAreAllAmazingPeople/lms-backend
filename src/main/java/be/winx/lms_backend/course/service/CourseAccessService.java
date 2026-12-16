package be.winx.lms_backend.course.service;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Which courses a user may see. The role check is here and not in {@code CourseController}, so that every
 * caller of this service (REST and MCP alike) gets it.
 */
@Service
@Transactional(readOnly = true)
public class CourseAccessService {

    private static final Logger log = LoggerFactory.getLogger(CourseAccessService.class);

    private final CourseService courseService;
    private final CourseRepository courseRepository;
    private final EnrollmentService enrollmentService;
    private final UserService userService;

    public CourseAccessService(CourseService courseService, CourseRepository courseRepository,
                               EnrollmentService enrollmentService, UserService userService) {
        this.courseService = courseService;
        this.courseRepository = courseRepository;
        this.enrollmentService = enrollmentService;
        this.userService = userService;
    }

    /** The courses the caller may see, sorted by name: every course for a coach, those of their classes for a student. */
    @CoachOrStudent
    public List<Course> getVisibleCourses() {
        log.info("getVisibleCourses called");

        User user = userService.getCurrentUser();

        return switch (user.getRole()) {
            case COACH -> courseService.getCourses();
            case STUDENT -> courseRepository.findAllForStudentOrderByName(user.getId());
            default -> throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId()
                    + " is not allowed to view courses.");
        };
    }

    /** One course, if the caller may see it. */
    @CoachOrStudent
    public Course getVisibleCourse(UUID courseId) {
        log.info("getVisibleCourse called for courseId={}", courseId);

        Course course = courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);
        return course;
    }
}
