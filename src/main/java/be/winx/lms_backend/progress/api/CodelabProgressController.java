package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.progress.api.dto.CodelabProgressDto;
import be.winx.lms_backend.progress.domain.requests.UpdateProgressRequest;
import be.winx.lms_backend.progress.service.ProgressService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * The status the calling student gives a codelab of a course (PRO-1). The course in the URL is
 * only used to check access: the status belongs to the codelab (docs/domain-rules.md §6).
 */
@RestController
@RequestMapping(path = "/api/courses/{courseId}/codelabs/{codelabId}/progress")
public class CodelabProgressController {

    private static final Logger log = LoggerFactory.getLogger(CodelabProgressController.class);

    private final ProgressService progressService;
    private final ProgressMapper progressMapper;

    public CodelabProgressController(ProgressService progressService, ProgressMapper progressMapper) {
        this.progressService = progressService;
        this.progressMapper = progressMapper;
    }

    @PutMapping
    public CodelabProgressDto updateStatus(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable UUID courseId,
                                           @PathVariable UUID codelabId,
                                           @RequestBody @Valid UpdateProgressRequest request) {
        log.info("PUT /api/courses/{}/codelabs/{}/progress called by keycloakId={}", courseId, codelabId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return progressMapper.toDto(progressService.updateStatus(userKeycloakId, courseId, codelabId, request.status()));
    }
}
