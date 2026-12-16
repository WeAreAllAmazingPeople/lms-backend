package be.winx.lms_backend.post.mcp;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.post.api.PostMapper;
import be.winx.lms_backend.post.api.dto.CodelabPostDto;
import be.winx.lms_backend.post.api.dto.CodelabPostReplyDto;
import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;
import be.winx.lms_backend.post.domain.Mood;
import be.winx.lms_backend.post.service.PostService;
import be.winx.lms_backend.post.service.PostThread;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * The discussion tools only pass the arguments on to {@link PostService} and map the result.
 * Who may read and write in a class and which content is valid is tested on the service.
 */
@ExtendWith(MockitoExtension.class)
class PostToolsTest {

    private static final UUID CLASS_GROUP_ID = UUID.randomUUID();
    private static final UUID CODELAB_ID = UUID.randomUUID();

    private final User coach = new User(UUID.randomUUID(), "Coach", "coach@test.test", Role.COACH);
    private final User student = new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT);
    private final CodelabPost post = new CodelabPost(new ClassGroup("JAVA_2026_09", coach),
            new Codelab("Streams kata", "Filter and map", null), student, "How do I start?", Mood.CONFUSED);

    @Mock
    private PostService postService;

    private PostTools postTools;

    @BeforeEach
    void setUp() {
        postTools = new PostTools(postService, new PostMapper());
    }

    @Test
    void getCodelabDiscussion_returnsThePostsWithTheirReplies() {
        CodelabPostReply reply = new CodelabPostReply(post, coach, "Read the docs first.", null);
        when(postService.getDiscussion(CLASS_GROUP_ID, CODELAB_ID))
                .thenReturn(List.of(new PostThread(post, List.of(reply))));

        List<CodelabPostDto> discussion = postTools.getCodelabDiscussion(CLASS_GROUP_ID, CODELAB_ID);

        assertThat(discussion).singleElement().satisfies(thread -> {
            assertThat(thread.content()).isEqualTo("How do I start?");
            assertThat(thread.replies()).extracting(CodelabPostReplyDto::content)
                    .containsExactly("Read the docs first.");
        });
    }

    @Test
    void createCodelabPost_createsThePost() {
        when(postService.createPost(CLASS_GROUP_ID, CODELAB_ID, "How do I start?", Mood.CONFUSED)).thenReturn(post);

        CodelabPostDto created = postTools.createCodelabPost(CLASS_GROUP_ID, CODELAB_ID, "How do I start?", Mood.CONFUSED);

        assertThat(created.content()).isEqualTo("How do I start?");
        assertThat(created.mood()).isEqualTo(Mood.CONFUSED);
        assertThat(created.replies()).isEmpty();
    }

    @Test
    void replyToPost_createsTheReply() {
        UUID postId = UUID.randomUUID();
        when(postService.createReply(postId, "Read the docs first.", null))
                .thenReturn(new CodelabPostReply(post, coach, "Read the docs first.", null));

        CodelabPostReplyDto reply = postTools.replyToPost(postId, "Read the docs first.", null);

        assertThat(reply.content()).isEqualTo("Read the docs first.");
        assertThat(reply.author().displayName()).isEqualTo("Coach");
    }
}
