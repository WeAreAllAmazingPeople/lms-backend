package be.winx.lms_backend.post.api.dto;

import be.winx.lms_backend.post.domain.Mood;

import java.time.Instant;
import java.util.UUID;

public record CodelabPostReplyDto(
        UUID id,
        AuthorDto author,
        String content,
        Mood mood,
        Instant createdAt
) {
}
