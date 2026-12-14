package be.winx.lms_backend.codelab.api;

import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.service.CodelabService;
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
 * The codelabs of one submodule, seen through a course. Unlike {@link SubmoduleCodelabController}
 * (coaches only), students who may see the course can use this one too.
 */
@RestController
@RequestMapping(path = "/api/courses/{courseId}/submodules/{submoduleId}/codelabs")
public class CourseSubmoduleCodelabController {

    private static final Logger log = LoggerFactory.getLogger(CourseSubmoduleCodelabController.class);

    private final CodelabService codelabService;
    private final CodelabMapper codelabMapper;

    public CourseSubmoduleCodelabController(CodelabService codelabService, CodelabMapper codelabMapper) {
        this.codelabService = codelabService;
        this.codelabMapper = codelabMapper;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<CodelabDto> getCodelabsForCourseSubmodule(@AuthenticationPrincipal Jwt jwt,
                                                          @PathVariable UUID courseId,
                                                          @PathVariable UUID submoduleId) {
        log.info("GET /api/courses/{}/submodules/{}/codelabs called by keycloakId={}",
                courseId, submoduleId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return codelabMapper.toDto(codelabService.getCodelabsForCourseSubmodule(userKeycloakId, courseId, submoduleId));
    }
}
