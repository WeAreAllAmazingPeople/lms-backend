package be.winx.lms_backend.codelab.api;

import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.domain.requests.CreateCodelabRequest;
import be.winx.lms_backend.codelab.domain.requests.UpdateCodelabRequest;
import be.winx.lms_backend.codelab.service.CodelabService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/codelabs")
public class CodelabController {

    private static final Logger log = LoggerFactory.getLogger(CodelabController.class);

    private final CodelabMapper codelabMapper;
    private final CodelabService codelabService;

    public CodelabController(CodelabMapper codelabMapper, CodelabService codelabService) {
        this.codelabMapper = codelabMapper;
        this.codelabService = codelabService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CodelabDto createCodelab(@RequestBody @Valid CreateCodelabRequest request) {
        log.info("POST /api/codelabs called");
        return codelabMapper.toDto(codelabService.createCodelab(request.name(), request.description(), request.url(), request.submoduleId()));
    }

    @GetMapping
    public List<CodelabDto> getAllCodelabs() {
        log.info("GET /api/codelabs called");
        return codelabMapper.toDto(codelabService.getAllCodelabs());
    }

    @PutMapping(path = "/{codelabId}")
    public CodelabDto updateCodelab(@PathVariable UUID codelabId,
                                    @RequestBody @Valid UpdateCodelabRequest request) {
        log.info("PUT /api/codelabs/{} called", codelabId);
        return codelabMapper.toDto(codelabService.updateCodelab(codelabId, request.name(), request.description(), request.url()));
    }

    @GetMapping(path = "/{codelabId}")
    public CodelabDto getCodelab(@PathVariable UUID codelabId) {
        log.info("GET /api/codelabs/{} called", codelabId);
        return codelabMapper.toDto(codelabService.getCodelab(codelabId));
    }




}
