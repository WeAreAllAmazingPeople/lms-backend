package be.winx.lms_backend.post.api;

import be.winx.lms_backend.post.api.dto.AuthorDto;
import be.winx.lms_backend.post.api.dto.CodelabPostDto;
import be.winx.lms_backend.post.api.dto.CodelabPostReplyDto;
import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;
import be.winx.lms_backend.post.service.PostThread;
import be.winx.lms_backend.user.domain.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PostMapper {

    public List<CodelabPostDto> toDto(List<PostThread> threads) {
        return threads.stream().map(this::toDto).toList();
    }

    public CodelabPostDto toDto(PostThread thread) {
        return toDto(thread.post(), thread.replies());
    }

    /**
     * A post that was just created: it has no replies yet.
     */
    public CodelabPostDto toDto(CodelabPost post) {
        return toDto(post, List.of());
    }

    public CodelabPostReplyDto toDto(CodelabPostReply reply) {
        return new CodelabPostReplyDto(
                reply.getId(),
                toAuthorDto(reply.getAuthor()),
                reply.getContent(),
                reply.getMood(),
                reply.getCreatedAt());
    }

    private CodelabPostDto toDto(CodelabPost post, List<CodelabPostReply> replies) {
        return new CodelabPostDto(
                post.getId(),
                toAuthorDto(post.getAuthor()),
                post.getContent(),
                post.getMood(),
                post.getCreatedAt(),
                replies.stream().map(this::toDto).toList());
    }

    private AuthorDto toAuthorDto(User author) {
        return new AuthorDto(author.getId(), author.getDisplayName(), author.getRole());
    }
}
