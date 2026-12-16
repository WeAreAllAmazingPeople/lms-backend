package be.winx.lms_backend.class_group.api.dto;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * A class. {@code courseId} is null when no course is linked yet.
 */
public record ClassGroupDto(
        UUID id,
        String name,
        @Nullable UUID courseId
) {
}