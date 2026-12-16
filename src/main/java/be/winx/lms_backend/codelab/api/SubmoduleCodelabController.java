package be.winx.lms_backend.codelab.api;

import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.service.CodelabService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/submodules/{submoduleId}/codelabs")
public class SubmoduleCodelabController {

    private static final Logger log = LoggerFactory.getLogger(SubmoduleCodelabController.class);

    private final CodelabMapper codelabMapper;
    private final CodelabService codelabService;


    public SubmoduleCodelabController(CodelabMapper codelabMapper, CodelabService codelabService) {
        this.codelabMapper = codelabMapper;
        this.codelabService = codelabService;
    }

    @GetMapping
    public List<CodelabDto> getCodelabForSubmodule(@PathVariable UUID submoduleId) {
        log.info("GET /api/submodules/{}/codelabs called", submoduleId);
        return codelabMapper.toDto(codelabService.getCodelabsForSubmodule(submoduleId));
    }

    @PutMapping(path = "/{codelabId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkCodelab(@PathVariable UUID submoduleId,
                            @PathVariable UUID codelabId) {
        log.info("PUT /api/submodules/{}/codelabs/{} called", submoduleId, codelabId);
        codelabService.linkCodelabToSubmodule(submoduleId, codelabId);
    }

    @DeleteMapping(path = "/{codelabId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlinkCodelab(@PathVariable UUID submoduleId,
                              @PathVariable UUID codelabId) {
        log.info("DELETE /api/submodules/{}/codelabs/{} called", submoduleId, codelabId);
        codelabService.unlinkCodelabFromSubmodule(submoduleId, codelabId);
    }

}
