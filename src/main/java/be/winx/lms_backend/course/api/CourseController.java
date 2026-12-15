package be.winx.lms_backend.course.api;

import be.winx.lms_backend.course.api.dto.CourseDto;
import be.winx.lms_backend.course.domain.requests.CreateCourseRequest;
import be.winx.lms_backend.course.domain.requests.UpdateCourseRequest;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.course.service.CourseService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for courses. Only translates HTTP to Java and back (validation, status codes, DTOs):
 * who may do what is decided in {@link CourseService}, so the MCP tools get the same checks.
 */
@RestController
@RequestMapping(path = "/api/courses")
public class CourseController {

    private static final Logger log = LoggerFactory.getLogger(CourseController.class);

    private final CourseService courseService;
    private final CourseAccessService courseAccessService;
    private final CourseMapper courseMapper;

    public CourseController(CourseService courseService, CourseAccessService courseAccessService, CourseMapper courseMapper) {
        this.courseService = courseService;
        this.courseAccessService = courseAccessService;
        this.courseMapper = courseMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDto createCourse(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid CreateCourseRequest createCourse) {
        log.info("POST /api/courses called by keycloakId={}", jwt.getSubject());
        return courseMapper.toDto(courseService.createCourse(createCourse.name()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    @ResponseStatus(HttpStatus.OK)
    public List<CourseDto> getCourses(@AuthenticationPrincipal Jwt jwt) {
        log.info("GET /api/courses called by keycloakId={}", jwt.getSubject());
        return courseAccessService.getVisibleCourses(UUID.fromString(jwt.getSubject())).stream()
                .map(courseMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    @ResponseStatus(HttpStatus.OK)
    public CourseDto getCourse(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        log.info("GET /api/courses/{} called by keycloakId={}", id, jwt.getSubject());
        return courseMapper.toDto(courseAccessService.getVisibleCourse(UUID.fromString(jwt.getSubject()), id));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CourseDto updateCourse(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                  @Valid @RequestBody UpdateCourseRequest updateCourseRequest) {
        log.info("PUT /api/courses/ called by keycloakId={}", jwt.getSubject());
        return courseMapper.toDto(courseService.renameCourse(id, updateCourseRequest.name()));
    }
}