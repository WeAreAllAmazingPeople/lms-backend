package be.winx.lms_backend.codelab.mcp;

import be.winx.lms_backend.codelab.api.CodelabMapper;
import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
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
 * MCP tools for the coach's codelab library and for the codelabs of a submodule: the AI-assistant counterpart
 * of {@code CodelabController} and {@code SubmoduleCodelabController}. The codelabs of one course are in
 * {@link CourseCodelabTools}.
 * <p>
 * Thin, like the controllers: log, call {@link CodelabService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link CodelabService} decides who may do what and which arguments
 * it accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class CodelabTools {

    private static final Logger log = LoggerFactory.getLogger(CodelabTools.class);

    private final CodelabService codelabService;
    private final CodelabMapper codelabMapper;

    public CodelabTools(CodelabService codelabService, CodelabMapper codelabMapper) {
        this.codelabService = codelabService;
        this.codelabMapper = codelabMapper;
    }

    @McpTool(name = "list_codelabs",
            title = "List codelabs",
            description = "List codelabs (exercises) from the codelab library. Without submoduleId: every codelab, "
                    + "sorted by name, whatever submodule it is part of (or none). With submoduleId: only the "
                    + "codelabs of that submodule, in the order of the submodule. Only coaches may do this; to see "
                    + "the codelabs of a course, use list_course_codelabs instead. Returns each codelab's id, name, "
                    + "description and url.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<CodelabDto> listCodelabs(
            @McpToolParam(description = "Optional: the id (UUID) of a submodule, as returned by list_submodules or "
                    + "list_course_submodules, to get only that submodule's codelabs.", required = false)
            @Nullable UUID submoduleId) {
        log.info("MCP list_codelabs called for submoduleId={}", submoduleId);
        List<Codelab> codelabs = submoduleId == null
                ? codelabService.getAllCodelabs()
                : codelabService.getCodelabsForSubmodule(submoduleId);
        return codelabMapper.toDto(codelabs);
    }

    @McpTool(name = "get_codelab",
            title = "Get a codelab",
            description = "Get one codelab from the codelab library by its id. Only coaches may do this; to get a "
                    + "codelab of a course, use get_course_codelab instead. Returns the codelab's id, name, "
                    + "description and url.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public CodelabDto getCodelab(
            @McpToolParam(description = "The id (UUID) of the codelab, as returned by list_codelabs or "
                    + "list_course_codelabs.", required = true)
            UUID codelabId) {
        log.info("MCP get_codelab called for codelabId={}", codelabId);
        return codelabMapper.toDto(codelabService.getCodelab(codelabId));
    }

    @McpTool(name = "create_codelab",
            title = "Create a codelab",
            description = "Create a new codelab. Only coaches may do this. With submoduleId, the codelab is also "
                    + "added to that submodule, as its last codelab; without it, the codelab is only in the codelab "
                    + "library until it is added to a submodule with link_codelab_to_submodule. Every call creates "
                    + "a new codelab. Returns the new codelab's id, name, description and url.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public CodelabDto createCodelab(
            @McpToolParam(description = "The name of the codelab, at most 255 characters.", required = true)
            String name,
            @McpToolParam(description = "What the student has to do in the codelab, at most 1000 characters.",
                    required = true)
            String description,
            @McpToolParam(description = "Optional: a link to the exercise, such as a repository, at most 255 "
                    + "characters.", required = false)
            @Nullable String url,
            @McpToolParam(description = "Optional: the id (UUID) of the submodule to add the codelab to, as "
                    + "returned by list_submodules or list_course_submodules.", required = false)
            @Nullable UUID submoduleId) {
        log.info("MCP create_codelab called for submoduleId={}", submoduleId);
        return codelabMapper.toDto(codelabService.createCodelab(name, description, url, submoduleId));
    }

    @McpTool(name = "update_codelab",
            title = "Update a codelab",
            description = "Replace the name, description and url of an existing codelab. Only coaches may do this. "
                    + "A codelab exists only once, so the change shows up in every submodule and course it is part "
                    + "of. A url that is left out is removed. Returns the updated codelab.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public CodelabDto updateCodelab(
            @McpToolParam(description = "The id (UUID) of the codelab, as returned by list_codelabs or "
                    + "list_course_codelabs.", required = true)
            UUID codelabId,
            @McpToolParam(description = "The new name of the codelab, at most 255 characters.", required = true)
            String name,
            @McpToolParam(description = "The new description of the codelab, at most 1000 characters.",
                    required = true)
            String description,
            @McpToolParam(description = "Optional: the new link to the exercise, at most 255 characters.",
                    required = false)
            @Nullable String url) {
        log.info("MCP update_codelab called for codelabId={}", codelabId);
        return codelabMapper.toDto(codelabService.updateCodelab(codelabId, name, description, url));
    }

    @McpTool(name = "link_codelab_to_submodule",
            title = "Add a codelab to a submodule",
            description = "Add an existing codelab to a submodule, as its last codelab. Only coaches may do this. "
                    + "A codelab can be part of several submodules. Linking a codelab that is already part of the "
                    + "submodule changes nothing. Returns nothing; use list_codelabs with the submoduleId to see the "
                    + "result.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public void linkCodelabToSubmodule(
            @McpToolParam(description = "The id (UUID) of the submodule, as returned by list_submodules or "
                    + "list_course_submodules.", required = true)
            UUID submoduleId,
            @McpToolParam(description = "The id (UUID) of the codelab to add, as returned by list_codelabs.",
                    required = true)
            UUID codelabId) {
        log.info("MCP link_codelab_to_submodule called for submoduleId={} and codelabId={}", submoduleId, codelabId);
        codelabService.linkCodelabToSubmodule(submoduleId, codelabId);
    }

    @McpTool(name = "unlink_codelab_from_submodule",
            title = "Remove a codelab from a submodule",
            description = "Remove a codelab from a submodule. Only coaches may do this. The codelab itself is not "
                    + "deleted and stays in the other submodules it is part of. Unlinking a codelab that is not part "
                    + "of the submodule changes nothing. Returns nothing.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = true,
                    openWorldHint = false))
    public void unlinkCodelabFromSubmodule(
            @McpToolParam(description = "The id (UUID) of the submodule, as returned by list_submodules or "
                    + "list_course_submodules.", required = true)
            UUID submoduleId,
            @McpToolParam(description = "The id (UUID) of the codelab to remove, as returned by list_codelabs "
                    + "with this submoduleId.", required = true)
            UUID codelabId) {
        log.info("MCP unlink_codelab_from_submodule called for submoduleId={} and codelabId={}",
                submoduleId, codelabId);
        codelabService.unlinkCodelabFromSubmodule(submoduleId, codelabId);
    }
}
