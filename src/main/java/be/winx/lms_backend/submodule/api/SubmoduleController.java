package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.submodule.api.dto.SubmoduleDto;
import be.winx.lms_backend.submodule.domain.requests.CreateSubmoduleRequest;
import be.winx.lms_backend.submodule.domain.requests.UpdateSubmoduleRequest;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/submodules")
public class SubmoduleController {

    private static final Logger log = LoggerFactory.getLogger(SubmoduleController.class);

    private final SubmoduleService submoduleService;
    private final SubmoduleMapper submoduleMapper;

    public SubmoduleController(SubmoduleService submoduleService, SubmoduleMapper submoduleMapper) {
        this.submoduleService = submoduleService;
        this.submoduleMapper = submoduleMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubmoduleDto createSubmodule(@RequestBody @Valid CreateSubmoduleRequest request) {
        log.info("POST /api/submodules called");
        return submoduleMapper.toDto(submoduleService.createSubmodule(request.name(), request.moduleId()));
    }

    @GetMapping
    public List<SubmoduleDto> getAllSubmodules() {
        log.info("GET /api/submodules called");
        return submoduleService.getAllSubmodules().stream()
                .map(submoduleMapper::toDto)
                .toList();
    }

    @GetMapping(path = "/{id}")
    public SubmoduleDto getSubmodule(@PathVariable UUID id) {
        log.info("GET /api/submodules/{} called", id);
        return submoduleMapper.toDto(submoduleService.getSubmodule(id));
    }

    @PutMapping(path = "/{id}")
    public SubmoduleDto updateSubmodule(@PathVariable UUID id,
                                        @RequestBody @Valid UpdateSubmoduleRequest request) {
        log.info("PUT /api/submodules/{} called", id);
        return submoduleMapper.toDto(submoduleService.renameSubmodule(id, request.name()));
    }
}
