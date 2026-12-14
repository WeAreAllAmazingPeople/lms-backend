package be.winx.lms_backend.common.mcp;

import be.winx.lms_backend.common.exception.BusinessException;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ErrorResponse;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.exc.InvalidFormatException;

import java.util.List;

/**
 * Turns an exception thrown by an MCP tool into the same list of {@link ErrorResponse} the REST API returns
 * (see {@code GlobalExceptionHandler}), so an AI assistant gets the same clear, English messages as the web app.
 * Unknown exceptions are logged and hidden behind a generic message, so no internal detail reaches the client.
 */
@Component
public class McpErrorTranslator {

    static final String PERMISSION_DENIED = "You do not have permission to perform this action";
    static final String UNEXPECTED_ERROR = "An unexpected error occurred";

    private static final Logger log = LoggerFactory.getLogger(McpErrorTranslator.class);

    public List<ErrorResponse> toErrors(Throwable exception) {
        // A tool argument that cannot be converted, such as a courseId that is not a UUID. Spring AI wraps
        // Jackson's exception in an IllegalStateException, so look at the root cause.
        if (rootCauseOf(exception) instanceof InvalidFormatException invalid) {
            log.warn("MCP tool call with an invalid argument value for type {}", invalid.getTargetType().getSimpleName());
            return List.of(new ErrorResponse(null, "Invalid value '%s': expected a %s"
                    .formatted(invalid.getValue(), invalid.getTargetType().getSimpleName())));
        }

        return switch (exception) {
            case BusinessException e -> List.of(new ErrorResponse(e.getField(), e.getMessage()));
            case NotFoundException e -> List.of(new ErrorResponse(null, e.getMessage()));
            case ConflictException e -> List.of(new ErrorResponse(null, e.getMessage()));
            case ForbiddenException e -> List.of(new ErrorResponse(null, e.getMessage()));
            case AccessDeniedException e -> {
                log.warn("MCP tool call denied: {}", e.getMessage());
                yield List.of(new ErrorResponse(null, PERMISSION_DENIED));
            }
            case ConstraintViolationException e -> e.getConstraintViolations().stream()
                    .map(violation -> new ErrorResponse(fieldOf(violation), violation.getMessage()))
                    .toList();
            default -> {
                log.error("Unexpected error in MCP tool call", exception);
                yield List.of(new ErrorResponse(null, UNEXPECTED_ERROR));
            }
        };
    }

    private static Throwable rootCauseOf(Throwable exception) {
        Throwable cause = exception;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    /**
     * The name of the invalid field or parameter: the last node of the path, so {@code createCourse.name}
     * becomes {@code name}.
     */
    private static String fieldOf(ConstraintViolation<?> violation) {
        String field = null;
        for (Path.Node node : violation.getPropertyPath()) {
            field = node.getName();
        }
        return field;
    }
}
