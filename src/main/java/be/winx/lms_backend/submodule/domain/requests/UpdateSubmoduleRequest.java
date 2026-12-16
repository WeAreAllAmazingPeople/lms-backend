package be.winx.lms_backend.submodule.domain.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/submodules/{id}}: the new name of the submodule.
 * The maximum is the length of the {@code submodules.name} column.
 */
public record UpdateSubmoduleRequest(
        @NotBlank
        @Size(max = 255)
        String name
) {
}
