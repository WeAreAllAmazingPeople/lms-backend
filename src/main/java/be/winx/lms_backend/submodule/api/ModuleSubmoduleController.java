package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.submodule.api.dto.SubmoduleDto;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;


@RestController
@RequestMapping(path = "/api/modules/{moduleId}/submodules")
public class ModuleSubmoduleController {

    private static final Logger log = LoggerFactory.getLogger(ModuleSubmoduleController.class);

    private final SubmoduleService submoduleService;
    private final SubmoduleMapper submoduleMapper;

    public ModuleSubmoduleController(SubmoduleService submoduleService, SubmoduleMapper submoduleMapper) {
        this.submoduleService = submoduleService;
        this.submoduleMapper = submoduleMapper;
    }

    @GetMapping
    public List<SubmoduleDto> getSubmodulesForModule(@PathVariable UUID moduleId) {
        log.info("GET /api/modules/{}/submodules called", moduleId);
        return submoduleService.getSubmodulesForModule(moduleId).stream()
                .map(submoduleMapper::toDto)
                .toList();
    }

    @PutMapping("/{submoduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkSubmodule(@PathVariable UUID moduleId,
                              @PathVariable UUID submoduleId) {
        log.info("PUT /api/modules/{}/submodules/{} called", moduleId, submoduleId);
        submoduleService.linkSubmoduleToModule(moduleId, submoduleId);
    }

    @DeleteMapping("/{submoduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkSubmodule(@PathVariable UUID moduleId,
                                @PathVariable UUID submoduleId) {
        log.info("DELETE /api/modules/{}/submodules/{} called", moduleId, submoduleId);
        submoduleService.unlinkSubmoduleFromModule(moduleId, submoduleId);
    }
}
