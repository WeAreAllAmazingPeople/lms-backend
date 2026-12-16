package be.winx.lms_backend.common.exception;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("BusinessException with a field returns its status, field and message")
    void givenBusinessExceptionWithField_whenHandled_thenReturnsItsStatusAndFieldError() {
        BusinessException ex = new BusinessException("email", "email address is already registered", HttpStatus.CONFLICT);

        ResponseEntity<List<ErrorResponse>> response = handler.handleBusiness(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse("email", "email address is already registered")), response.getBody());
    }

    @Test
    @DisplayName("BusinessException without a field returns a null field")
    void givenBusinessExceptionWithoutField_whenHandled_thenFieldIsNull() {
        BusinessException ex = new BusinessException("Course is full", HttpStatus.BAD_REQUEST);

        ResponseEntity<List<ErrorResponse>> response = handler.handleBusiness(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse(null, "Course is full")), response.getBody());
    }

    @Test
    @DisplayName("NotFoundException returns 404 with its message")
    void givenNotFoundException_whenHandled_thenReturns404WithMessage() {
        NotFoundException ex = NotFoundException.courseNotFound(UUID.randomUUID());

        ResponseEntity<List<ErrorResponse>> response = handler.handleNotFound(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse(null, ex.getMessage())), response.getBody());
    }

    @Test
    @DisplayName("Validation errors return 400 with one error per field")
    void givenInvalidField_whenHandled_thenReturns400WithFieldErrors() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "must be a well-formed email address"));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<List<ErrorResponse>> response = handler.handleValidation(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse("email", "must be a well-formed email address")), response.getBody());
    }

    @Test
    @DisplayName("Invalid service method arguments return 400 with one error per parameter")
    void givenConstraintViolation_whenHandled_thenReturns400WithParameterErrors() throws NoSuchMethodException {
        Method rename = Renamer.class.getDeclaredMethod("rename", String.class);
        var violations = Validation.buildDefaultValidatorFactory().getValidator().forExecutables()
                .validateParameters(new Renamer(), rename, new Object[]{" "});

        ResponseEntity<List<ErrorResponse>> response =
                handler.handleConstraintViolation(new ConstraintViolationException(violations));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse("name", "name is required")), response.getBody());
    }

    @Test
    @DisplayName("Path or query parameter of the wrong type returns 400 with the parameter name")
    void givenTypeMismatch_whenHandled_thenReturns400WithParameterName() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("courseId");

        ResponseEntity<List<ErrorResponse>> response = handler.handleTypeMismatch(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse("courseId", "Invalid value for parameter courseId")), response.getBody());
    }

    @Test
    @DisplayName("Unreadable body returns 400 'Malformed request body'")
    void givenMalformedBody_whenHandled_thenReturns400() {
        ResponseEntity<List<ErrorResponse>> response =
                handler.handleUnreadable(mock(HttpMessageNotReadableException.class));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse(null, "Malformed request body")), response.getBody());
    }

    @Test
    @DisplayName("Unknown URL returns 404 'Resource not found'")
    void givenUnknownResource_whenHandled_thenReturns404() {
        ResponseEntity<List<ErrorResponse>> response =
                handler.handleNotFound(mock(NoResourceFoundException.class));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse(null, "Resource not found")), response.getBody());
    }

    @Test
    @DisplayName("Any other exception returns 500 with a generic message")
    void givenUnexpectedException_whenHandled_thenReturns500() {
        ResponseEntity<List<ErrorResponse>> response = handler.handleUnexpected(new RuntimeException("boom"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(List.of(new ErrorResponse(null, "An unexpected error occurred")), response.getBody());
    }

    static class Renamer {

        void rename(@NotBlank(message = "name is required") String name) {
        }
    }
}
