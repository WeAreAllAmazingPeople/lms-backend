package be.winx.lms_backend.submodule.domain.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * @param moduleId optional: the module to link the new submodule to right away
 */
public record CreateSubmoduleRequest(
        @NotBlank
        @Size(max = 255)
        String name,

        @Nullable
        UUID moduleId
) {
}
