package be.winx.lms_backend.progress.mcp;

import be.winx.lms_backend.progress.api.ProgressMapper;
import be.winx.lms_backend.progress.api.dto.CodelabProgressDto;
import be.winx.lms_backend.progress.api.dto.CourseProgressDto;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.service.ProgressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * MCP tools for a student's own progress: the AI-assistant counterpart of {@code CodelabProgressController}
 * and {@code CourseProgressController}.
 * <p>
 * Thin, like the controllers: log, call {@link ProgressService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link ProgressService} decides who has progress and which status it
 * accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling} turns the
 * exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class ProgressTools {

    private static final Logger log = LoggerFactory.getLogger(ProgressTools.class);

    private final ProgressService progressService;
    private final ProgressMapper progressMapper;

    public ProgressTools(ProgressService progressService, ProgressMapper progressMapper) {
        this.progressService = progressService;
        this.progressMapper = progressMapper;
    }

    @McpTool(name = "update_codelab_progress",
            title = "Set the status of a codelab",
            description = "Set the caller's status for a codelab of a course, e.g. to mark it as done. Only students "
                    + "may do this, for the courses of their classes. The status belongs to the codelab, so it also "
                    + "shows in other courses that contain the same codelab. Get the course id from list_courses and "
                    + "the codelab id (by its name) from list_course_codelabs. Returns the codelab id, the new status "
                    + "and when it was changed.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public CodelabProgressDto updateCodelabProgress(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "The id (UUID) of the codelab, as returned by list_course_codelabs.",
                    required = true)
            UUID codelabId,
            @McpToolParam(description = "The new status, one of NOT_STARTED, BUSY, FEEDBACK_NEEDED, STUCK, TESTING, "
                    + "REFACTORING or DONE. Only DONE counts as completed.", required = true)
            ProgressStatus status) {
        log.info("MCP update_codelab_progress called for courseId={} and codelabId={}", courseId, codelabId);
        return progressMapper.toDto(progressService.updateStatus(courseId, codelabId, status));
    }

    @McpTool(name = "get_my_course_progress",
            title = "Get my progress on a course",
            description = "Get the caller's progress on a course of one of their classes. Only students may do "
                    + "this. Returns the number of done codelabs and the total for the course, for each module "
                    + "(by moduleId) and for each submodule (by submoduleId), and the status of every codelab (by "
                    + "codelabId); a codelab without a status is NOT_STARTED. Use list_course_modules, "
                    + "list_course_submodules and list_course_codelabs to get the names that go with the ids.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public CourseProgressDto getMyCourseProgress(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId) {
        log.info("MCP get_my_course_progress called for courseId={}", courseId);
        return progressMapper.toDto(progressService.getMyCourseProgress(courseId));
    }
}
