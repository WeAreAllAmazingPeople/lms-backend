package be.winx.lms_backend.class_group.api;

import be.winx.lms_backend.class_group.api.dto.ClassGroupDto;
import be.winx.lms_backend.class_group.api.dto.ClassGroupOverviewDto;
import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.domain.request.LinkCourseRequest;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/class-groups")
public class ClassGroupController {

    private static final Logger log = LoggerFactory.getLogger(ClassGroupController.class);

    private final ClassGroupService classGroupService;
    private final ClassGroupMapper classGroupMapper;

    public ClassGroupController(ClassGroupService classGroupService, ClassGroupMapper classGroupMapper) {
        this.classGroupService = classGroupService;
        this.classGroupMapper = classGroupMapper;
    }

    @PostMapping(consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassGroupDto createGroupClass(@Valid @RequestBody CreateClassGroupRequest createClassGroupRequest) {
        log.info("POST /class-groups called");

        return classGroupMapper.toDto(classGroupService.createClassGroup(createClassGroupRequest));
    }

    @GetMapping(produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public List<ClassGroupDto> getAllClassGroups() {
        log.info("GET /class-groups called");

        return classGroupService.getAllClassGroups()
                .stream()
                .map(classGroupMapper::toDto)
                .toList();
    }

    @GetMapping(path = "/mine", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public List<ClassGroupDto> getMyClassGroups() {
        log.info("GET /class-groups/mine called");

        return classGroupService.getMyClassGroups()
                .stream()
                .map(classGroupMapper::toDto)
                .toList();
    }

    @GetMapping(path = "/{classGroupId}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ClassGroupOverviewDto getClassGroupOverview(@PathVariable UUID classGroupId) {
        log.info("GET /class-groups/{} called", classGroupId);

        // service does the "member of this class" check.
        return classGroupMapper.toOverviewDto(classGroupService.getClassGroupOverview(classGroupId));
    }

    @PutMapping(path = "/{classGroupId}/course", consumes = "application/json")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void linkCourse(@PathVariable UUID classGroupId,
                           @Valid @RequestBody LinkCourseRequest linkCourseRequest) {
        log.info("PUT /class-groups/{}/course called", classGroupId);

        // service does the "coach of this class" check.
        classGroupService.linkCourse(classGroupId, linkCourseRequest.courseId());
    }
}