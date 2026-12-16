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
 * MCP tools for the submodules of a course: the AI-assistant counterpart of {@code CourseSubmoduleController}.
 * Thin, with no role check: {@link SubmoduleService} decides who may see the course.
 */
@Component
public class CourseSubmoduleTools {

    private static final Logger log = LoggerFactory.getLogger(CourseSubmoduleTools.class);

    private final SubmoduleService submoduleService;
    private final SubmoduleMapper submoduleMapper;

    public CourseSubmoduleTools(SubmoduleService submoduleService, SubmoduleMapper submoduleMapper) {
        this.submoduleService = submoduleService;
        this.submoduleMapper = submoduleMapper;
    }

    @McpTool(name = "list_course_submodules",
            description = "List the submodules of a course. Without moduleId: every submodule of the course once, "
                    + "sorted by name. With moduleId: only the submodules of that module, in the order of the module. "
                    + "Coaches see every course, students only the courses of their classes. Returns each submodule's "
                    + "id and name. Get the course id from list_courses and the module id from list_course_modules.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<SubmoduleDto> listCourseSubmodules(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "Optional: the id (UUID) of a module of the course, as returned by "
                    + "list_course_modules, to get only that module's submodules.", required = false)
            @Nullable UUID moduleId) {
        log.info("MCP list_course_submodules called for courseId={} and moduleId={}",
                courseId, moduleId);
        List<Submodule> submodules = moduleId == null
                ? submoduleService.getSubmodulesForCourse(courseId)
                : submoduleService.getSubmodulesForCourseModule(courseId, moduleId);
        return submoduleMapper.toDto(submodules);
    }

    @McpTool(name = "get_course_submodule",
            title = "Get a submodule of a course",
            description = "Get one submodule of a course by its id. Coaches see every course, students only the "
                    + "courses of their classes. A submodule that is not part of any module of the course is not "
                    + "found. Returns the submodule's id and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public SubmoduleDto getCourseSubmodule(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "The id (UUID) of the submodule, as returned by list_course_submodules.",
                    required = true)
            UUID submoduleId) {
        log.info("MCP get_course_submodule called for courseId={} and submoduleId={}", courseId, submoduleId);
        return submoduleMapper.toDto(submoduleService.getSubmoduleForCourse(courseId, submoduleId));
    }
}