package be.winx.lms_backend.class_group.api;

import be.winx.lms_backend.class_group.api.dto.ClassGroupDto;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * The classes that follow a course. Used to pick the class of a codelab discussion (CDD-2):
 * coaches see every class of the course, students only their own.
 */
@RestController
@RequestMapping(path = "/api/courses/{courseId}/class-groups")
public class CourseClassGroupController {

    private static final Logger log = LoggerFactory.getLogger(CourseClassGroupController.class);

    private final ClassGroupService classGroupService;
    private final ClassGroupMapper classGroupMapper;

    public CourseClassGroupController(ClassGroupService classGroupService, ClassGroupMapper classGroupMapper) {
        this.classGroupService = classGroupService;
        this.classGroupMapper = classGroupMapper;
    }

    @GetMapping(produces = "application/json")
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<ClassGroupDto> getClassGroupsForCourse(@AuthenticationPrincipal Jwt jwt,
                                                       @PathVariable UUID courseId) {
        log.info("GET /api/courses/{}/class-groups called by keycloakId={}", courseId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return classGroupService.getClassGroupsForCourse(userKeycloakId, courseId)
                .stream()
                .map(classGroupMapper::toDto)
                .toList();
    }
}
