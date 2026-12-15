package be.winx.lms_backend.course.mcp;

import be.winx.lms_backend.common.security.CurrentUser;
import be.winx.lms_backend.course.api.CourseMapper;
import be.winx.lms_backend.course.api.dto.CourseDto;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.course.service.CourseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * MCP tools for courses: the AI-assistant counterpart of {@code CourseController}.
 * <p>
 * As thin as the controller: log, call the service, map to the existing DTO. There is deliberately
 * <b>no role check here</b>: the services decide who may do what, for REST and MCP alike. Reading goes
 * through {@link CourseAccessService}, so a student only sees the courses of their classes; creating and
 * renaming go through {@link CourseService}.
 * When the service refuses, it throws an exception, which the MCP server returns to the client as a
 * tool result with {@code isError: true}.
 */
@Component
public class CourseTools {

    private static final Logger log = LoggerFactory.getLogger(CourseTools.class);

    private final CourseService courseService;
    private final CourseAccessService courseAccessService;
    private final CourseMapper courseMapper;
    private final CurrentUser currentUser;

    public CourseTools(CourseService courseService, CourseAccessService courseAccessService,
                       CourseMapper courseMapper, CurrentUser currentUser) {
        this.courseService = courseService;
        this.courseAccessService = courseAccessService;
        this.courseMapper = courseMapper;
        this.currentUser = currentUser;
    }

    @McpTool(name = "list_courses",
            description = "List the courses the user may see, sorted by name: every course for a coach, "
                    + "the courses of their classes for a student. Returns each course's id and name; "
                    + "use the id with the other course tools.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<CourseDto> listCourses() {
        UUID keycloakId = currentUser.keycloakId();
        log.info("MCP list_courses called by keycloakId={}", keycloakId);
        return courseAccessService.getVisibleCourses(keycloakId).stream()
                .map(courseMapper::toDto)
                .toList();
    }

    @McpTool(name = "get_course",
            description = "Get one course by its id, if the user may see it. Returns the course's id and name.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public CourseDto getCourse(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId) {
        UUID keycloakId = currentUser.keycloakId();
        log.info("MCP get_course called for courseId={} by keycloakId={}", courseId, keycloakId);
        return courseMapper.toDto(courseAccessService.getVisibleCourse(keycloakId, courseId));
    }

    @McpTool(name = "create_course",
            description = "Create a new, empty course. Only coaches may do this. Returns the new course's id and name.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public CourseDto createCourse(
            @McpToolParam(description = "The name of the course, at most 255 characters.", required = true)
            String name) {
        log.info("MCP create_course called by keycloakId={}", currentUser.keycloakId());
        return courseMapper.toDto(courseService.createCourse(name));
    }

    @McpTool(name = "rename_course",
            description = "Give an existing course a new name. Only coaches may do this. Returns the renamed course.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public CourseDto renameCourse(
            @McpToolParam(description = "The id (UUID) of the course, as returned by list_courses.", required = true)
            UUID courseId,
            @McpToolParam(description = "The new name of the course, at most 255 characters.", required = true)
            String name) {
        log.info("MCP rename_course called for courseId={} by keycloakId={}", courseId, currentUser.keycloakId());
        return courseMapper.toDto(courseService.renameCourse(courseId, name));
    }
}
