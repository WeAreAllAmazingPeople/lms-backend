package be.winx.lms_backend.progress.api.dto;

import java.util.List;

/**
 * The calling student's progress on a course. Counts, not percentages: the client decides how to
 * round and show them, and can also show "3 of 5".
 */
public record CourseProgressDto(
        int done,
        int total,
        List<ModuleProgressDto> modules
) {
}
