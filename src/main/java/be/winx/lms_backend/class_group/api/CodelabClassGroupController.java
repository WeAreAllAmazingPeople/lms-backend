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
 * The classes that follow a codelab: every class whose course contains it. Used by a coach who opens
 * a codelab from the library (not through a course) to pick the class of its discussion (CDD-2).
 * Coaches only: they may read every discussion, students go through their course instead.
 */
@RestController
@RequestMapping(path = "/api/codelabs/{codelabId}/class-groups")
public class CodelabClassGroupController {

    private static final Logger log = LoggerFactory.getLogger(CodelabClassGroupController.class);

    private final ClassGroupService classGroupService;
    private final ClassGroupMapper classGroupMapper;

    public CodelabClassGroupController(ClassGroupService classGroupService, ClassGroupMapper classGroupMapper) {
        this.classGroupService = classGroupService;
        this.classGroupMapper = classGroupMapper;
    }

    @GetMapping(produces = "application/json")
    @PreAuthorize("hasRole('COACH')")
    public List<ClassGroupDto> getClassGroupsForCodelab(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable UUID codelabId) {
        log.info("GET /api/codelabs/{}/class-groups called by keycloakId={}", codelabId, jwt.getSubject());
        return classGroupService.getClassGroupsForCodelab(codelabId)
                .stream()
                .map(classGroupMapper::toDto)
                .toList();
    }
}
