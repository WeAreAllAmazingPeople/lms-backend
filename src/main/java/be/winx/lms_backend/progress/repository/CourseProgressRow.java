package be.winx.lms_backend.progress.repository;

import be.winx.lms_backend.progress.domain.ProgressStatus;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * One path through a course (module → submodule → codelab) with the student's status on that codelab.
 * A module without submodules, or a submodule without codelabs, still gives a row, with the lower
 * levels null, so it can be shown with 0 codelabs. The status is null when the student never picked one.
 */
public record CourseProgressRow(
        UUID moduleId,
        @Nullable UUID submoduleId,
        @Nullable UUID codelabId,
        @Nullable ProgressStatus status
) {
}
