package be.winx.lms_backend.post.service;

import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;

import java.util.List;

/**
 * A post with its replies, oldest first.
 */
public record PostThread(
        CodelabPost post,
        List<CodelabPostReply> replies
) {
    public PostThread {
        replies = List.copyOf(replies);
    }
}
