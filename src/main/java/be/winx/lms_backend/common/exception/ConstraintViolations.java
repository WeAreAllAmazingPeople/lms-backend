package be.winx.lms_backend.common.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;

import java.util.List;

/**
 * Turns the violations of a service method's parameter constraints into our error format. Shared by
 * {@link GlobalExceptionHandler} (REST) and the MCP error translator, so both report invalid input the same way.
 */
public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    public static List<ErrorResponse> toErrors(ConstraintViolationException exception) {
        return exception.getConstraintViolations().stream()
                .map(violation -> new ErrorResponse(fieldOf(violation), violation.getMessage()))
                .toList();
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
