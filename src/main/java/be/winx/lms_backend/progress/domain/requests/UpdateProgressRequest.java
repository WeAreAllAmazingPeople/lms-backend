package be.winx.lms_backend.progress.domain.requests;

import be.winx.lms_backend.progress.domain.ProgressStatus;
import jakarta.validation.constraints.NotNull;

/**
 * The body of a status change. Which codelab it is for comes from the URL, not from the body.
 */
public record UpdateProgressRequest(
        @NotNull
        ProgressStatus status
) {
}
