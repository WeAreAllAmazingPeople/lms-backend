package be.winx.lms_backend.class_group.mcp;

import be.winx.lms_backend.class_group.api.ClassGroupMapper;
import be.winx.lms_backend.class_group.api.dto.ClassGroupDto;
import be.winx.lms_backend.class_group.api.dto.ClassGroupOverviewDto;
import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * MCP tools for classes: the AI-assistant counterpart of {@code ClassGroupController},
 * {@code CourseClassGroupController} and {@code CodelabClassGroupController}.
 * <p>
 * Thin, like the controllers: log, call {@link ClassGroupService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link ClassGroupService} decides who may do what and which arguments
 * it accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class ClassGroupTools {

    private static final Logger log = LoggerFactory.getLogger(ClassGroupTools.class);

    private final ClassGroupService classGroupService;
    private final ClassGroupMapper classGroupMapper;

    public ClassGroupTools(ClassGroupService classGroupService, ClassGroupMapper classGroupMapper) {
        this.classGroupService = classGroupService;
        this.classGroupMapper = classGroupMapper;
    }

    @McpTool(name = "create_class_group",
            title = "Create a class",
            description = "Create a new class, with the caller as its coach. Only coaches may do this. The name must "
                    + "follow the format <TOPIC>_YYYY_MM (uppercase letters, a 4-digit year and a month 01-12, e.g. "
                    + "JAVA_2026_09) and must be unique. With courseId, the class follows that course right away; "
                    + "without it, link a course later with link_course_to_class_group. Returns the new class's id, "
                    + "name and courseId.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public ClassGroupDto createClassGroup(
            @McpToolParam(description = "The name of the class, in the format <TOPIC>_YYYY_MM, e.g. JAVA_2026_09.",
                    required = true)
            String name,
            @McpToolParam(description = "Optional: the id (UUID) of the course the class follows, as returned by "
                    + "list_courses.", required = false)
            @Nullable UUID courseId) {
        log.info("MCP create_class_group called for courseId={}", courseId);
        return classGroupMapper.toDto(classGroupService.createClassGroup(new CreateClassGroupRequest(name, courseId)));
    }

    @McpTool(name = "list_class_groups",
            title = "List all classes",
            description = "List every class of the LMS, whoever teaches it. Coaches and students may do this, e.g. "
                    + "to find a class to enroll in. To get only the caller's own classes, use list_my_class_groups. "
                    + "Returns each class's id, name and courseId (null when no course is linked yet).",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<ClassGroupDto> listClassGroups() {
        log.info("MCP list_class_groups called");
        return classGroupMapper.toDto(classGroupService.getAllClassGroups());
    }

    @McpTool(name = "list_my_class_groups",
            title = "List my classes",
            description = "List the caller's own classes: the classes a coach teaches, or the classes a student is "
                    + "enrolled in, sorted by name. Returns each class's id, name and courseId (null when no course "
                    + "is linked yet); the courseId can be used with the course tools.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<ClassGroupDto> listMyClassGroups() {
        log.info("MCP list_my_class_groups called");
        return classGroupMapper.toDto(classGroupService.getMyClassGroups());
    }

    @McpTool(name = "get_class_group",
            title = "Get a class with its members",
            description = "Get one class with its members: its coaches (sorted by name) and its students, each with "
                    + "their user id, display name and email. Only a coach or student of the class may do this. "
                    + "Returns the class's id, name, coaches and students.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public ClassGroupOverviewDto getClassGroup(
            @McpToolParam(description = "The id (UUID) of the class, as returned by list_my_class_groups or "
                    + "list_class_groups.", required = true)
            UUID classGroupId) {
        log.info("MCP get_class_group called for classGroupId={}", classGroupId);
        return classGroupMapper.toOverviewDto(classGroupService.getClassGroupOverview(classGroupId));
    }

    @McpTool(name = "link_course_to_class_group",
            title = "Let a class follow a course",
            description = "Set the course a class follows; a class follows one course, so this replaces the course "
                    + "it followed before. Only a coach of the class may do this. Linking the course the class "
                    + "already follows changes nothing. Returns nothing.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public void linkCourseToClassGroup(
            @McpToolParam(description = "The id (UUID) of the class, as returned by list_my_class_groups.",
                    required = true)
            UUID classGroupId,
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId) {
        log.info("MCP link_course_to_class_group called for classGroupId={} and courseId={}", classGroupId, courseId);
        classGroupService.linkCourse(classGroupId, courseId);
    }

    @McpTool(name = "list_course_class_groups",
            title = "List the classes of a course",
            description = "List the classes that follow a course, sorted by name: coaches get every class of the "
                    + "course, students only the ones they are enrolled in. Use a class id from here with "
                    + "get_codelab_discussion to read the discussion of a codelab of the course. Returns each "
                    + "class's id, name and courseId.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<ClassGroupDto> listCourseClassGroups(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId) {
        log.info("MCP list_course_class_groups called for courseId={}", courseId);
        return classGroupMapper.toDto(classGroupService.getClassGroupsForCourse(courseId));
    }

    @McpTool(name = "list_codelab_class_groups",
            title = "List the classes that follow a codelab",
            description = "List every class whose course contains a codelab, sorted by name. Only coaches may do "
                    + "this. Use a class id from here with get_codelab_discussion to read that class's discussion "
                    + "of the codelab. Returns each class's id, name and courseId.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<ClassGroupDto> listCodelabClassGroups(
            @McpToolParam(description = "The id (UUID) of the codelab, as returned by list_codelabs or "
                    + "list_course_codelabs.", required = true)
            UUID codelabId) {
        log.info("MCP list_codelab_class_groups called for codelabId={}", codelabId);
        return classGroupMapper.toDto(classGroupService.getClassGroupsForCodelab(codelabId));
    }
}
