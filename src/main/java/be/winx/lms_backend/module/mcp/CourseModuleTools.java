package be.winx.lms_backend.module.mcp;

import be.winx.lms_backend.module.api.ModuleMapper;
import be.winx.lms_backend.module.api.dto.ModuleDto;
import be.winx.lms_backend.module.service.ModuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * MCP tools for the modules of a course: the AI-assistant counterpart of {@code CourseModuleController}.
 * <p>
 * Thin, like the controller: log, call {@link ModuleService}, map to the existing DTO. There is deliberately
 * <b>no role check here</b>: {@link ModuleService} decides who may see a course and who may link or unlink
 * modules, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class CourseModuleTools {

    private static final Logger log = LoggerFactory.getLogger(CourseModuleTools.class);

    private final ModuleService moduleService;
    private final ModuleMapper moduleMapper;

    public CourseModuleTools(ModuleService moduleService, ModuleMapper moduleMapper) {
        this.moduleService = moduleService;
        this.moduleMapper = moduleMapper;
    }

    @McpTool(name = "list_course_modules",
            description = "List the modules of a course, in the order of the course. Coaches see the modules of "
                    + "every course, students only those of the courses of their classes. Returns each module's id "
                    + "and name. Get the course id from list_courses.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<ModuleDto> listCourseModules(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId) {
        log.info("MCP list_course_modules called for courseId={}", courseId);
        return moduleService.getModulesForCourse(courseId).stream()
                .map(moduleMapper::toDto)
                .toList();
    }

    @McpTool(name = "get_course_module",
            title = "Get a module of a course",
            description = "Get one module of a course by its id. Coaches see the modules of every course, students "
                    + "only those of the courses of their classes. A module that is not part of the course is not "
                    + "found. Returns the module's id and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public ModuleDto getCourseModule(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "The id (UUID) of the module, as returned by list_course_modules.",
                    required = true)
            UUID moduleId) {
        log.info("MCP get_course_module called for courseId={} and moduleId={}", courseId, moduleId);
        return moduleMapper.toDto(moduleService.getModuleForCourse(courseId, moduleId));
    }

    @McpTool(name = "link_module_to_course",
            description = "Add an existing module to a course, as its last module. Only coaches may do this. "
                    + "Linking a module that is already part of the course changes nothing. Returns nothing. "
                    + "Get the course id from list_courses. Get the module id from list_course_modules of a course "
                    + "that already contains the module.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public void linkModuleToCourse(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "The id (UUID) of the module to add to the course.", required = true)
            UUID moduleId) {
        log.info("MCP link_module_to_course called for courseId={} and moduleId={}",
                courseId, moduleId);
        moduleService.linkModuleToCourse(courseId, moduleId);
    }

    @McpTool(name = "unlink_module_from_course",
            description = "Remove a module from a course. Only coaches may do this. The module itself is not "
                    + "deleted and stays in the other courses it is part of. Unlinking a module that is not part "
                    + "of the course changes nothing. Returns nothing. Get the ids from list_courses and "
                    + "list_course_modules.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = true, idempotentHint = true,
                    openWorldHint = false))
    public void unlinkModuleFromCourse(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "The id (UUID) of the module to remove, as returned by list_course_modules.",
                    required = true)
            UUID moduleId) {
        log.info("MCP unlink_module_from_course called for courseId={} and moduleId={}",
                courseId, moduleId);
        moduleService.unlinkModuleFromCourse(courseId, moduleId);
    }
}