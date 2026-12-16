package be.winx.lms_backend.class_group.domain.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LinkCourseRequest(
        @NotNull(message = "Course is a required field.")
        UUID courseId
) {
}
