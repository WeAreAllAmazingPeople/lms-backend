package be.winx.lms_backend.module.api;

import be.winx.lms_backend.module.api.dto.ModuleDto;
import be.winx.lms_backend.module.service.ModuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * The modules of a course: listing them, getting one, and linking or unlinking a module.
 */
@RestController
@RequestMapping(path = "/api/courses/{courseId}/modules")
public class CourseModuleController {

    private static final Logger log = LoggerFactory.getLogger(CourseModuleController.class);

    private final ModuleService moduleService;
    private final ModuleMapper moduleMapper;

    public CourseModuleController(ModuleService moduleService, ModuleMapper moduleMapper) {
        this.moduleService = moduleService;
        this.moduleMapper = moduleMapper;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<ModuleDto> getModulesForCourse(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID courseId) {
        log.info("GET /api/courses/{}/modules called by keycloakId={}", courseId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return moduleService.getModulesForCourse(userKeycloakId, courseId).stream()
                .map(moduleMapper::toDto)
                .toList();
    }

    @GetMapping("/{moduleId}")
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public ModuleDto getModuleForCourse(@AuthenticationPrincipal Jwt jwt,
                                        @PathVariable UUID courseId,
                                        @PathVariable UUID moduleId) {
        log.info("GET /api/courses/{}/modules/{} called by keycloakId={}", courseId, moduleId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return moduleMapper.toDto(moduleService.getModuleForCourse(userKeycloakId, courseId, moduleId));
    }

    @PutMapping("/{moduleId}")
    @PreAuthorize("hasRole('COACH')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkModule(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID courseId, @PathVariable UUID moduleId) {
        log.info("PUT /api/courses/{}/modules/{} called by keycloakId={}", courseId, moduleId, jwt.getSubject());
        moduleService.linkModuleToCourse(courseId, moduleId);
    }

    @DeleteMapping("/{moduleId}")
    @PreAuthorize("hasRole('COACH')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkModule(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID courseId, @PathVariable UUID moduleId) {
        log.info("DELETE /api/courses/{}/modules/{} called by keycloakId={}", courseId, moduleId, jwt.getSubject());
        moduleService.unlinkModuleFromCourse(courseId, moduleId);
    }
}
