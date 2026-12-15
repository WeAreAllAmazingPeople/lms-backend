package be.winx.lms_backend.common.mcp;

import be.winx.lms_backend.common.exception.BusinessException;
import be.winx.lms_backend.common.exception.ErrorResponse;
import be.winx.lms_backend.common.exception.NotFoundException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class McpErrorTranslatorTest {

    private final McpErrorTranslator translator = new McpErrorTranslator();

    @Test
    void notFound_keepsItsMessage() {
        UUID courseId = UUID.randomUUID();

        assertThat(translator.toErrors(NotFoundException.courseNotFound(courseId)))
                .containsExactly(new ErrorResponse(null, "Course with Id " + courseId + " not found."));
    }

    @Test
    void businessException_keepsFieldAndMessage() {
        assertThat(translator.toErrors(new BusinessException("email", "email already exists", HttpStatus.CONFLICT)))
                .containsExactly(new ErrorResponse("email", "email already exists"));
    }

    @Test
    void accessDenied_becomesPermissionMessage() {
        assertThat(translator.toErrors(new AccessDeniedException("Access Denied")))
                .containsExactly(new ErrorResponse(null, "You do not have permission to perform this action"));
    }

    @Test
    void constraintViolation_becomesOneErrorPerInvalidField() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        var violations = validator.validate(new NamedThing(" "));

        assertThat(translator.toErrors(new ConstraintViolationException(violations)))
                .containsExactly(new ErrorResponse("name", "name is required"));
    }

    @Test
    void invalidArgumentValue_namesTheValueAndExpectedType() {
        var invalid = new InvalidFormatException(null, "Cannot deserialize value", "not-a-uuid", UUID.class);
        var wrapped = new IllegalStateException("Conversion from JSON to java.util.UUID failed", invalid);

        assertThat(translator.toErrors(wrapped))
                .containsExactly(new ErrorResponse(null, "Invalid value 'not-a-uuid': expected a UUID"));
    }

    @Test
    void unexpectedException_hidesItsMessage() {
        assertThat(translator.toErrors(new IllegalStateException("could not execute statement: SQL [insert ...]")))
                .containsExactly(new ErrorResponse(null, "An unexpected error occurred"));
    }

    private record NamedThing(@NotBlank(message = "name is required") String name) {
    }
}
