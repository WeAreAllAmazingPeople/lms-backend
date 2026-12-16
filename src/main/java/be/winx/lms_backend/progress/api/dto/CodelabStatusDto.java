package be.winx.lms_backend.progress.api.dto;

import be.winx.lms_backend.progress.domain.ProgressStatus;

import java.util.UUID;

public record CodelabStatusDto(
        UUID codelabId,
        ProgressStatus status
) {
}
