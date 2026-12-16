package be.winx.lms_backend.enrollment.mcp;

import be.winx.lms_backend.enrollment.api.EnrollmentDto;
import be.winx.lms_backend.enrollment.api.EnrollmentMapper;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * MCP tool for enrolling in a class: the AI-assistant counterpart of {@code EnrollmentController}.
 * Thin, with no role check: {@link EnrollmentService} decides who may enroll.
 */
@Component
public class EnrollmentTools {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentTools.class);

    private final EnrollmentService enrollmentService;
    private final EnrollmentMapper enrollmentMapper;

    public EnrollmentTools(EnrollmentService enrollmentService, EnrollmentMapper enrollmentMapper) {
        this.enrollmentService = enrollmentService;
        this.enrollmentMapper = enrollmentMapper;
    }

    @McpTool(name = "enroll_in_class_group",
            title = "Enroll in a class",
            description = "Enroll the caller in a class, so they can follow the class's course. Only students may "
                    + "do this. Enrolling in a class the student is already enrolled in is refused. Returns the "
                    + "enrollment's id and the class (id, name, courseId).",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public EnrollmentDto enrollInClassGroup(
            @McpToolParam(description = "The id (UUID) of the class, as returned by list_class_groups.",
                    required = true)
            UUID classGroupId) {
        log.info("MCP enroll_in_class_group called for classGroupId={}", classGroupId);
        return enrollmentMapper.toDto(enrollmentService.enroll(classGroupId));
    }
}
