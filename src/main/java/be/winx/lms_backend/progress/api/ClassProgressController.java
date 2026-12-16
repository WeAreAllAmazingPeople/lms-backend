package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.progress.api.dto.StudentProgressDto;
import be.winx.lms_backend.progress.service.ProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * The progress of the students of a class on its course, for a coach of that class.
 */
@RestController
@RequestMapping(path = "/api/class-groups/{classGroupId}/progress")
public class ClassProgressController {

    private static final Logger log = LoggerFactory.getLogger(ClassProgressController.class);

    private final ProgressService progressService;
    private final ProgressMapper progressMapper;

    public ClassProgressController(ProgressService progressService, ProgressMapper progressMapper) {
        this.progressService = progressService;
        this.progressMapper = progressMapper;
    }

    @GetMapping
    public List<StudentProgressDto> getClassProgress(@PathVariable UUID classGroupId) {
        log.info("GET /api/class-groups/{}/progress called", classGroupId);
        return progressService.getClassProgress(classGroupId).stream()
                .map(progressMapper::toDto)
                .toList();
    }
}
