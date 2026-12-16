package be.winx.lms_backend.codelab.domain.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record CreateCodelabRequest(
        @NotBlank
        String name,

        @NotBlank
        String description,

        @Nullable
        String url,

        @Nullable
        UUID submoduleId
) {
}
