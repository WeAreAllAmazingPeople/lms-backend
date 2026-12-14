package be.winx.lms_backend.post.api.dto;

import be.winx.lms_backend.post.domain.Mood;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A post with its replies, oldest first. A new post has an empty list of replies.
 */
public record CodelabPostDto(
        UUID id,
        AuthorDto author,
        String content,
        Mood mood,
        Instant createdAt,
        List<CodelabPostReplyDto> replies
) {
}
