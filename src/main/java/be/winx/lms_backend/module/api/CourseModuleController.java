package be.winx.lms_backend.module.api;

import be.winx.lms_backend.module.api.dto.ModuleDto;
import be.winx.lms_backend.module.service.ModuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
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
    public List<ModuleDto> getModulesForCourse(@PathVariable UUID courseId) {
        log.info("GET /api/courses/{}/modules called", courseId);
        return moduleService.getModulesForCourse(courseId).stream()
                .map(moduleMapper::toDto)
                .toList();
    }

    @GetMapping("/{moduleId}")
    public ModuleDto getModuleForCourse(@PathVariable UUID courseId,
                                        @PathVariable UUID moduleId) {
        log.info("GET /api/courses/{}/modules/{} called", courseId, moduleId);
        return moduleMapper.toDto(moduleService.getModuleForCourse(courseId, moduleId));
    }

    @PutMapping("/{moduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkModule(@PathVariable UUID courseId, @PathVariable UUID moduleId) {
        log.info("PUT /api/courses/{}/modules/{} called", courseId, moduleId);
        moduleService.linkModuleToCourse(courseId, moduleId);
    }

    @DeleteMapping("/{moduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkModule(@PathVariable UUID courseId, @PathVariable UUID moduleId) {
        log.info("DELETE /api/courses/{}/modules/{} called", courseId, moduleId);
        moduleService.unlinkModuleFromCourse(courseId, moduleId);
    }
}
