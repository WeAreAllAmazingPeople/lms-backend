package be.winx.lms_backend.progress.api.dto;

import java.util.UUID;

/** One row of {@code GET /api/class-groups/{id}/progress}. */
public record StudentProgressDto(
        UUID studentId,
        String displayName,
        int done,
        int total
) {
}
