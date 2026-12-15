package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.progress.api.dto.CourseProgressDto;
import be.winx.lms_backend.progress.service.ProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * The calling student's progress on a course, on every level (PRO-1 to PRO-4).
 */
@RestController
@RequestMapping(path = "/api/courses/{courseId}/progress")
public class CourseProgressController {

    private static final Logger log = LoggerFactory.getLogger(CourseProgressController.class);

    private final ProgressService progressService;
    private final ProgressMapper progressMapper;

    public CourseProgressController(ProgressService progressService, ProgressMapper progressMapper) {
        this.progressService = progressService;
        this.progressMapper = progressMapper;
    }

    @GetMapping(path = "/me")
    public CourseProgressDto getMyCourseProgress(@AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable UUID courseId) {
        log.info("GET /api/courses/{}/progress/me called by keycloakId={}", courseId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return progressMapper.toDto(progressService.getMyCourseProgress(userKeycloakId, courseId));
    }
}
