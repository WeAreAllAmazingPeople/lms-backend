package be.winx.lms_backend.codelab.api;

import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * The codelabs of a course: every distinct codelab reachable through its modules and submodules,
 * optionally only those of one submodule, and a single codelab of the course.
 */
@RestController
@RequestMapping(path = "/api/courses/{courseId}/codelabs")
public class CourseCodelabController {

    private static final Logger log = LoggerFactory.getLogger(CourseCodelabController.class);

    private final CodelabService codelabService;
    private final CodelabMapper codelabMapper;

    public CourseCodelabController(CodelabService codelabService, CodelabMapper codelabMapper) {
        this.codelabService = codelabService;
        this.codelabMapper = codelabMapper;
    }

    /**
     * The codelabs of a course. With {@code submoduleId}, only those of that submodule of the
     * course, in the order of the submodule; without it, all distinct codelabs of the course, by name.
     */
    @GetMapping
    public List<CodelabDto> getCodelabsForCourse(@PathVariable UUID courseId,
                                                 @RequestParam(required = false) @Nullable UUID submoduleId) {
        log.info("GET /api/courses/{}/codelabs?submoduleId={} called", courseId, submoduleId);
        List<Codelab> codelabs = submoduleId == null
                ? codelabService.getCodelabsForCourse(courseId)
                : codelabService.getCodelabsForCourseSubmodule(courseId, submoduleId);
        return codelabMapper.toDto(codelabs);
    }

    @GetMapping(path = "/{codelabId}")
    public CodelabDto getCodelabByIdForCourse(@PathVariable UUID courseId,
                                              @PathVariable UUID codelabId) {
        log.info("GET /api/courses/{}/codelabs/{} called", courseId, codelabId);
        return codelabMapper.toDto(codelabService.getCodelabByIdForCourse(courseId, codelabId));
    }
}
