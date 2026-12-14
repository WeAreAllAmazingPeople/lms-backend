package be.winx.lms_backend.post.api.dto;

import be.winx.lms_backend.user.domain.Role;

import java.util.UUID;

/**
 * Who wrote a post or reply. Only what the discussion needs: no email (data minimization).
 */
public record AuthorDto(
        UUID id,
        String displayName,
        Role role
) {
}
