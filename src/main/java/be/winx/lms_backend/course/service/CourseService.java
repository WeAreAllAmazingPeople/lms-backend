package be.winx.lms_backend.course.service;

import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Courses: the rules for creating, reading and renaming them, including <b>who may do it</b>.
 * <p>
 * Authorization lives here and not in the controller, because both {@code CourseController} (REST)
 * and {@code CourseTools} (MCP) call this service. A check in the controller would not protect the
 * MCP path. {@code @PreAuthorize} works on any Spring bean: Spring wraps this service in a proxy that
 * evaluates the expression against the caller's token and throws {@code AccessDeniedException}
 * before the method runs when it fails.
 */
@Service
@Transactional(readOnly = true)
public class CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseService.class);

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional
    @PreAuthorize("hasRole('COACH')")
    public Course createCourse(String name) {
        log.info("createCourse called");

        Course created = courseRepository.save(new Course(name));
        log.info("New course {} created", created.getId());
        return created;
    }

    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public Course getCourse(UUID id) {
        log.info("getCourse called for id {}", id);
        return courseRepository.findById(id)
                .orElseThrow(() -> NotFoundException.courseNotFound(id));
    }

    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<Course> getCourses() {
        log.info("getCourses called");
        return courseRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    @PreAuthorize("hasRole('COACH')")
    public Course renameCourse(UUID id, String name) {
        log.info("renameCourse called for id={}", id);

        // A call on 'this' does not go through the Spring proxy, so getCourse's @PreAuthorize is NOT
        // checked here. That is fine: this method's own check (COACH) is stricter. Never rely on the
        // annotation of a method you call from inside the same class.
        Course course = this.getCourse(id);
        course.rename(name);
        log.info("Course {} renamed", id);
        return course;
    }
}
