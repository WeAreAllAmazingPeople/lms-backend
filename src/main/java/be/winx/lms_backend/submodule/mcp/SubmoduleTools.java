package be.winx.lms_backend.submodule.mcp;

import be.winx.lms_backend.submodule.api.SubmoduleMapper;
import be.winx.lms_backend.submodule.api.dto.SubmoduleDto;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.service.SubmoduleService;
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
 * MCP tools for the coach's submodule library and for the submodules of a module: the AI-assistant counterpart
 * of {@code SubmoduleController} and {@code ModuleSubmoduleController}. The submodules of one course are in
 * {@link CourseSubmoduleTools}.
 * <p>
 * Thin, like the controllers: log, call {@link SubmoduleService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link SubmoduleService} decides who may do what and which arguments
 * it accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class SubmoduleTools {

    private static final Logger log = LoggerFactory.getLogger(SubmoduleTools.class);

    private final SubmoduleService submoduleService;
    private final SubmoduleMapper submoduleMapper;

    public SubmoduleTools(SubmoduleService submoduleService, SubmoduleMapper submoduleMapper) {
        this.submoduleService = submoduleService;
        this.submoduleMapper = submoduleMapper;
    }

    @McpTool(name = "list_submodules",
            title = "List submodules",
            description = "List submodules from the submodule library. Without moduleId: every submodule, sorted "
                    + "by name, whatever module it is part of (or none). With moduleId: only the submodules of that "
                    + "module, in the order of the module. Only coaches may do this; to see the submodules of a "
                    + "course, use list_course_submodules instead. Returns each submodule's id and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<SubmoduleDto> listSubmodules(
            @McpToolParam(description = "Optional: the id (UUID) of a module, as returned by list_modules or "
                    + "list_course_modules, to get only that module's submodules.", required = false)
            @Nullable UUID moduleId) {
        log.info("MCP list_submodules called for moduleId={}", moduleId);
        List<Submodule> submodules = moduleId == null
                ? submoduleService.getAllSubmodules()
                : submoduleService.getSubmodulesForModule(moduleId);
        return submoduleMapper.toDto(submodules);
    }

    @McpTool(name = "get_submodule",
            title = "Get a submodule",
            description = "Get one submodule from the submodule library by its id. Only coaches may do this; to "
                    + "get a submodule of a course, use get_course_submodule instead. Returns the submodule's id "
                    + "and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public SubmoduleDto getSubmodule(
            @McpToolParam(description = "The id (UUID) of the submodule, as returned by list_submodules or "
                    + "list_course_submodules.", required = true)
            UUID submoduleId) {
        log.info("MCP get_submodule called for submoduleId={}", submoduleId);
        return submoduleMapper.toDto(submoduleService.getSubmodule(submoduleId));
    }

    @McpTool(name = "create_submodule",
            title = "Create a submodule",
            description = "Create a new, empty submodule. Only coaches may do this. With moduleId, the submodule "
                    + "is also added to that module, as its last submodule; without it, the submodule is only in "
                    + "the submodule library until it is added to a module with link_submodule_to_module. Every "
                    + "call creates a new submodule, even with a name that already exists. Returns the new "
                    + "submodule's id and name.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public SubmoduleDto createSubmodule(
            @McpToolParam(description = "The name of the submodule, at most 255 characters.", required = true)
            String name,
            @McpToolParam(description = "Optional: the id (UUID) of the module to add the submodule to, as "
                    + "returned by list_modules or list_course_modules.", required = false)
            @Nullable UUID moduleId) {
        log.info("MCP create_submodule called for moduleId={}", moduleId);
        return submoduleMapper.toDto(submoduleService.createSubmodule(name, moduleId));
    }

    @McpTool(name = "link_submodule_to_module",
            title = "Add a submodule to a module",
            description = "Add an existing submodule to a module, as its last submodule. Only coaches may do this. "
                    + "A submodule can be part of several modules. Linking a submodule that is already part of the "
                    + "module changes nothing. Returns nothing; use list_submodules with the moduleId to see the "
                    + "result.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public void linkSubmoduleToModule(
            @McpToolParam(description = "The id (UUID) of the module, as returned by list_modules or "
                    + "list_course_modules.", required = true)
            UUID moduleId,
            @McpToolParam(description = "The id (UUID) of the submodule to add, as returned by list_submodules.",
                    required = true)
            UUID submoduleId) {
        log.info("MCP link_submodule_to_module called for moduleId={} and submoduleId={}", moduleId, submoduleId);
        submoduleService.linkSubmoduleToModule(moduleId, submoduleId);
    }

    @McpTool(name = "unlink_submodule_from_module",
            title = "Remove a submodule from a module",
            description = "Remove a submodule from a module. Only coaches may do this. The submodule itself is not "
                    + "deleted and stays in the other modules it is part of. Unlinking a submodule that is not part "
                    + "of the module changes nothing. Returns nothing.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = true,
                    openWorldHint = false))
    public void unlinkSubmoduleFromModule(
            @McpToolParam(description = "The id (UUID) of the module, as returned by list_modules or "
                    + "list_course_modules.", required = true)
            UUID moduleId,
            @McpToolParam(description = "The id (UUID) of the submodule to remove, as returned by "
                    + "list_submodules with this moduleId.", required = true)
            UUID submoduleId) {
        log.info("MCP unlink_submodule_from_module called for moduleId={} and submoduleId={}",
                moduleId, submoduleId);
        submoduleService.unlinkSubmoduleFromModule(moduleId, submoduleId);
    }
}
