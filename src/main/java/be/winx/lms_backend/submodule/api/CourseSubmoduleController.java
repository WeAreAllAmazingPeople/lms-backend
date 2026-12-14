package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.submodule.api.dto.SubmoduleDto;
import be.winx.lms_backend.submodule.service.SubmoduleService;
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

@RestController
@RequestMapping(path = "/api/courses/{courseId}/submodules")
public class CourseSubmoduleController {

    private static final Logger log = LoggerFactory.getLogger(CourseSubmoduleController.class);

    private final SubmoduleService submoduleService;
    private final SubmoduleMapper submoduleMapper;

    public CourseSubmoduleController(SubmoduleService submoduleService, SubmoduleMapper submoduleMapper) {
        this.submoduleService = submoduleService;
        this.submoduleMapper = submoduleMapper;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<SubmoduleDto> getSubmodulesForCourse(@AuthenticationPrincipal Jwt jwt,
                                                     @PathVariable UUID courseId) {
        log.info("GET /api/courses/{}/submodules called by keycloakId={}", courseId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return submoduleMapper.toDto(submoduleService.getSubmodulesForCourse(userKeycloakId, courseId));
    }

    @GetMapping("/{submoduleId}")
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public SubmoduleDto getSubmoduleForCourse(@AuthenticationPrincipal Jwt jwt,
                                              @PathVariable UUID courseId,
                                              @PathVariable UUID submoduleId) {
        log.info("GET /api/courses/{}/submodules/{} called by keycloakId={}", courseId, submoduleId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return submoduleMapper.toDto(submoduleService.getSubmoduleForCourse(userKeycloakId, courseId, submoduleId));
    }
}
