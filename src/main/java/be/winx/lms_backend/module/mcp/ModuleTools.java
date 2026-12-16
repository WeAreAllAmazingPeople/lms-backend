package be.winx.lms_backend.module.mcp;

import be.winx.lms_backend.module.api.ModuleMapper;
import be.winx.lms_backend.module.api.dto.ModuleDto;
import be.winx.lms_backend.module.service.ModuleService;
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
 * MCP tools for the coach's module library: the AI-assistant counterpart of {@code ModuleController}.
 * The modules of one course are in {@link CourseModuleTools}.
 * <p>
 * Thin, like the controller: log, call {@link ModuleService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link ModuleService} decides who may do what and which arguments it
 * accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class ModuleTools {

    private static final Logger log = LoggerFactory.getLogger(ModuleTools.class);

    private final ModuleService moduleService;
    private final ModuleMapper moduleMapper;

    public ModuleTools(ModuleService moduleService, ModuleMapper moduleMapper) {
        this.moduleService = moduleService;
        this.moduleMapper = moduleMapper;
    }

    @McpTool(name = "list_modules",
            title = "List all modules",
            description = "List every module in the module library, sorted by name, whatever course it is part of "
                    + "(or none). Only coaches may do this; to see the modules of one course, use "
                    + "list_course_modules instead. Returns each module's id and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<ModuleDto> listModules() {
        log.info("MCP list_modules called");
        return moduleService.getAllModules().stream()
                .map(moduleMapper::toDto)
                .toList();
    }

    @McpTool(name = "get_module",
            title = "Get a module",
            description = "Get one module from the module library by its id. Only coaches may do this; to get a "
                    + "module of a course, use get_course_module instead. Returns the module's id and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public ModuleDto getModule(
            @McpToolParam(description = "The id (UUID) of the module, as returned by list_modules or "
                    + "list_course_modules.", required = true)
            UUID moduleId) {
        log.info("MCP get_module called for moduleId={}", moduleId);
        return moduleMapper.toDto(moduleService.getModule(moduleId));
    }

    @McpTool(name = "create_module",
            title = "Create a module",
            description = "Create a new, empty module. Only coaches may do this. With courseId, the module is "
                    + "also added to that course, as its last module; without it, the module is only in the "
                    + "module library until it is added to a course with link_module_to_course. Every call "
                    + "creates a new module, even with a name that already exists. Returns the new module's id "
                    + "and name.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public ModuleDto createModule(
            @McpToolParam(description = "The name of the module, at most 255 characters.", required = true)
            String name,
            @McpToolParam(description = "Optional: the id (UUID) of the course to add the module to, as "
                    + "returned by list_courses.", required = false)
            @Nullable UUID courseId) {
        log.info("MCP create_module called for courseId={}", courseId);
        return moduleMapper.toDto(moduleService.createModule(name, courseId));
    }

    @McpTool(name = "rename_module",
            title = "Rename a module",
            description = "Give an existing module a new name. Only coaches may do this. A module exists only "
                    + "once, so the new name shows up in every course the module is part of. Returns the renamed "
                    + "module.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public ModuleDto renameModule(
            @McpToolParam(description = "The id (UUID) of the module, as returned by list_modules or "
                    + "list_course_modules.", required = true)
            UUID moduleId,
            @McpToolParam(description = "The new name of the module, at most 255 characters.", required = true)
            String name) {
        log.info("MCP rename_module called for moduleId={}", moduleId);
        return moduleMapper.toDto(moduleService.renameModule(moduleId, name));
    }
}
