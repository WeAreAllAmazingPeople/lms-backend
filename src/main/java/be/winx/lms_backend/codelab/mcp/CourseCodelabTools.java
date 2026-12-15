package be.winx.lms_backend.codelab.mcp;

import be.winx.lms_backend.codelab.api.CodelabMapper;
import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.security.CurrentUser;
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
 * MCP tool for the codelabs of a course: the AI-assistant counterpart of {@code CourseCodelabController}.
 * Thin, with no role check: {@link CodelabService} decides who may see the course.
 */
@Component
public class CourseCodelabTools {

    private static final Logger log = LoggerFactory.getLogger(CourseCodelabTools.class);

    private final CodelabService codelabService;
    private final CodelabMapper codelabMapper;
    private final CurrentUser currentUser;

    public CourseCodelabTools(CodelabService codelabService, CodelabMapper codelabMapper, CurrentUser currentUser) {
        this.codelabService = codelabService;
        this.codelabMapper = codelabMapper;
        this.currentUser = currentUser;
    }

    @McpTool(name = "list_course_codelabs",
            description = "List the codelabs (exercises) of a course. Without submoduleId: every codelab of the "
                    + "course once, sorted by name. With submoduleId: only the codelabs of that submodule, in the "
                    + "order of the submodule. Coaches see every course, students only the courses of their classes. "
                    + "Returns each codelab's id, name, description and url. Get the course id from list_courses and "
                    + "the submodule id from list_course_submodules.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<CodelabDto> listCourseCodelabs(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "Optional: the id (UUID) of a submodule of the course, as returned by "
                    + "list_course_submodules, to get only that submodule's codelabs.", required = false)
            @Nullable UUID submoduleId) {
        UUID keycloakId = currentUser.keycloakId();
        log.info("MCP list_course_codelabs called for courseId={} and submoduleId={} by keycloakId={}",
                courseId, submoduleId, keycloakId);
        List<Codelab> codelabs = submoduleId == null
                ? codelabService.getCodelabsForCourse(keycloakId, courseId)
                : codelabService.getCodelabsForCourseSubmodule(keycloakId, courseId, submoduleId);
        return codelabMapper.toDto(codelabs);
    }
}