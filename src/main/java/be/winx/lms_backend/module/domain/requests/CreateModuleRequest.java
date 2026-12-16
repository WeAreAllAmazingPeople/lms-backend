package be.winx.lms_backend.module.domain.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * @param courseId optional: the course to link the new module to right away
 */
public record CreateModuleRequest(
        @NotBlank
        @Size(max = 255)
        String name,

        @Nullable
        UUID courseId
) {
}
