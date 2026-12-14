package be.winx.lms_backend.post.domain.requests;

import be.winx.lms_backend.post.domain.Mood;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * The body of a new post or reply: both have the same content rules (docs/domain-rules.md §8).
 * Where it belongs (class and codelab, or post) comes from the URL, not from the body.
 */
public record PostContentRequest(
        @NotBlank
        @Size(max = 1000)
        String content,

        @Nullable
        Mood mood
) {
}
