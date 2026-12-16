package be.winx.lms_backend.progress.api.dto;

import java.util.List;
import java.util.UUID;

public record ModuleProgressDto(
        UUID moduleId,
        int done,
        int total,
        List<SubmoduleProgressDto> submodules
) {
}
