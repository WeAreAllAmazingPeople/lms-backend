package be.winx.lms_backend.progress.api.dto;

import be.winx.lms_backend.progress.domain.ProgressStatus;

import java.time.Instant;
import java.util.UUID;

public record CodelabProgressDto(
        UUID codelabId,
        ProgressStatus status,
        Instant updatedAt
) {
}
