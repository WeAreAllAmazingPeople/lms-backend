package be.winx.lms_backend.post.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;
import be.winx.lms_backend.post.repository.CodelabPostReplyRepository;
import be.winx.lms_backend.post.repository.CodelabPostRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private CodelabPostRepository codelabPostRepository;

    @Mock
    private CodelabPostReplyRepository codelabPostReplyRepository;

    @Mock
    private CodelabService codelabService;

    @Mock
    private EnrollmentService enrollmentService;

    @Mock
    private ClassGroupService classGroupService;

    @Mock
    private UserService userService;

    @InjectMocks
    private PostService postService;

    @Test
    void createPost_whenUserMayNotAccessClass_throwsForbiddenExceptionAndSavesNothing() {
        UUID userKeycloakId = UUID.randomUUID();
        UUID classGroupId = UUID.randomUUID();
        doThrow(new ForbiddenException("Not allowed"))
                .when(enrollmentService).assertCanAccessClassGroup(userKeycloakId, classGroupId);

        assertThatThrownBy(() -> postService.createPost(userKeycloakId, classGroupId, UUID.randomUUID(), "Help!", null))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(codelabPostRepository);
    }

    @Test
    void createPost_whenCodelabIsNotPartOfClass_throwsNotFoundExceptionAndSavesNothing() {
        UUID classGroupId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        doThrow(NotFoundException.codelabNotFound(codelabId))
                .when(codelabService).assertCodelabPartOfClass(classGroupId, codelabId);

        assertThatThrownBy(() -> postService.createPost(UUID.randomUUID(), classGroupId, codelabId, "Help!", null))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Codelab with Id " + codelabId + " not found.");

        verifyNoInteractions(codelabPostRepository);
    }

    @Test
    void createReply_whenPostDoesNotExist_throwsNotFoundException() {
        UUID postId = UUID.randomUUID();
        when(codelabPostRepository.findById(postId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.createReply(UUID.randomUUID(), postId, "Me too.", null))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Post with Id " + postId + " not found.");

        verifyNoInteractions(codelabPostReplyRepository);
    }

    @Test
    void createReply_checksAccessOnTheClassOfThePost() {
        UUID userKeycloakId = UUID.randomUUID();
        CodelabPost post = post();
        UUID classGroupOfPost = post.getClassGroup().getId();
        when(codelabPostRepository.findById(post.getId())).thenReturn(Optional.of(post));
        doThrow(new ForbiddenException("Not allowed"))
                .when(enrollmentService).assertCanAccessClassGroup(userKeycloakId, classGroupOfPost);

        assertThatThrownBy(() -> postService.createReply(userKeycloakId, post.getId(), "Me too.", null))
                .isInstanceOf(ForbiddenException.class);

        verify(enrollmentService).assertCanAccessClassGroup(userKeycloakId, classGroupOfPost);
        verifyNoInteractions(codelabPostReplyRepository);
    }

    @Test
    void getDiscussion_putsEveryReplyUnderItsOwnPost() {
        CodelabPost postWithReplies = post();
        CodelabPost postWithoutReplies = post();
        CodelabPostReply firstReply = new CodelabPostReply(postWithReplies, user(Role.STUDENT), "No, I am stuck too.", null);
        CodelabPostReply secondReply = new CodelabPostReply(postWithReplies, user(Role.COACH), "Read chapter 3.", null);
        when(codelabPostRepository.findAllByClassGroupIdAndCodelabIdWithAuthor(any(), any()))
                .thenReturn(List.of(postWithReplies, postWithoutReplies));
        when(codelabPostReplyRepository.findAllByClassGroupIdAndCodelabIdWithAuthor(any(), any()))
                .thenReturn(List.of(firstReply, secondReply));

        List<PostThread> threads = postService.getDiscussion(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        assertThat(threads).extracting(PostThread::post).containsExactly(postWithReplies, postWithoutReplies);
        assertThat(threads.get(0).replies()).containsExactly(firstReply, secondReply);
        assertThat(threads.get(1).replies()).isEmpty();
    }

    private static CodelabPost post() {
        User coach = user(Role.COACH);
        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        ReflectionTestUtils.setField(classGroup, "id", UUID.randomUUID());
        Codelab codelab = new Codelab("Group with streams", "Learn to use groupingBy.", null);
        ReflectionTestUtils.setField(codelab, "id", UUID.randomUUID());

        CodelabPost post = new CodelabPost(classGroup, codelab, user(Role.STUDENT), "Does anyone understand part 2?", null);
        ReflectionTestUtils.setField(post, "id", UUID.randomUUID());
        return post;
    }

    private static User user(Role role) {
        User user = new User(UUID.randomUUID(), "Test user", "user-" + UUID.randomUUID() + "@test.test", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
