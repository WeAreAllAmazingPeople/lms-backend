package be.winx.lms_backend.course.mcp;

import be.winx.lms_backend.course.api.CourseMapper;
import be.winx.lms_backend.course.api.dto.CourseDto;
import be.winx.lms_backend.course.service.CourseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MCP tools for courses: the AI-assistant counterpart of {@code CourseController}.
 * As thin as the controller: log, call the service, map to the existing DTO.
 */
@Component
public class CourseTools {

    private static final Logger log = LoggerFactory.getLogger(CourseTools.class);

    private final CourseService courseService;
    private final CourseMapper courseMapper;

    public CourseTools(CourseService courseService, CourseMapper courseMapper) {
        this.courseService = courseService;
        this.courseMapper = courseMapper;
    }

    @McpTool(name = "list_courses",
            description = "List all courses in the LMS, sorted by name. Returns each course's id and name; "
                    + "use the id with the other course tools.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<CourseDto> listCourses() {
        log.info("MCP list_courses called by keycloakId={}",
                SecurityContextHolder.getContext().getAuthentication().getName());
        return courseService.getCourses().stream()
                .map(courseMapper::toDto)
                .toList();
    }
}
