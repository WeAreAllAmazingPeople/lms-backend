package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.submodule.api.dto.SubmoduleDto;
import be.winx.lms_backend.submodule.domain.requests.CreateSubmoduleRequest;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
    @PreAuthorize("hasRole('COACH')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmoduleDto createSubmodule(@AuthenticationPrincipal Jwt jwt,
                                        @RequestBody @Valid CreateSubmoduleRequest request) {
        log.info("POST /api/submodules called by keycloakId={}", jwt.getSubject());
        return submoduleMapper.toDto(submoduleService.createSubmodule(request.name(), request.moduleId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('COACH')")
    public List<SubmoduleDto> getAllSubmodules(@AuthenticationPrincipal Jwt jwt) {
        log.info("GET /api/submodules called by keycloakId={}", jwt.getSubject());
        return submoduleService.getAllSubmodules().stream()
                .map(submoduleMapper::toDto)
                .toList();
    }

    @GetMapping(path = "/{id}")
    @PreAuthorize("hasRole('COACH')")
    public SubmoduleDto getSubmodule(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable UUID id) {
        log.info("GET /api/submodules/{} called by keycloakId={}", id, jwt.getSubject());
        return submoduleMapper.toDto(submoduleService.getSubmodule(id));
    }
}
