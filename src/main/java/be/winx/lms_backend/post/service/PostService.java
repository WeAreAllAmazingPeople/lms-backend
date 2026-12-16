package be.winx.lms_backend.post.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;
import be.winx.lms_backend.post.domain.Mood;
import be.winx.lms_backend.post.repository.CodelabPostReplyRepository;
import be.winx.lms_backend.post.repository.CodelabPostRepository;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The discussion on a codelab within a class: posts and their replies (CDD-2, see docs/domain-rules.md §8).
 */
@Service
@Validated
@Transactional(readOnly = true)
public class PostService {

    private static final Logger log = LoggerFactory.getLogger(PostService.class);

    private final CodelabPostRepository codelabPostRepository;
    private final CodelabPostReplyRepository codelabPostReplyRepository;
    private final CodelabService codelabService;
    private final EnrollmentService enrollmentService;
    private final ClassGroupService classGroupService;
    private final UserService userService;

    public PostService(CodelabPostRepository codelabPostRepository,
                       CodelabPostReplyRepository codelabPostReplyRepository,
                       CodelabService codelabService,
                       EnrollmentService enrollmentService,
                       ClassGroupService classGroupService,
                       UserService userService) {
        this.codelabPostRepository = codelabPostRepository;
        this.codelabPostReplyRepository = codelabPostReplyRepository;
        this.codelabService = codelabService;
        this.enrollmentService = enrollmentService;
        this.classGroupService = classGroupService;
        this.userService = userService;
    }

    /** Starts a thread, written by the caller. */
    @Transactional
    @CoachOrStudent
    public CodelabPost createPost(UUID classGroupId, UUID codelabId,
                                  @NotBlank @Size(max = 1000) String content, @Nullable Mood mood) {
        log.info("createPost called for classGroupId={} and codelabId={}", classGroupId, codelabId);

        DiscussionContext context = getAccessibleDiscussionContext(classGroupId, codelabId);
        User author = userService.getCurrentUser();

        CodelabPost created = codelabPostRepository.save(
                new CodelabPost(context.classGroup(), context.codelab(), author, content, mood));

        log.info("New post {} created", created.getId());
        return created;
    }

    /** Replies to a post, as the caller. */
    @Transactional
    @CoachOrStudent
    public CodelabPostReply createReply(UUID postId, @NotBlank @Size(max = 1000) String content, @Nullable Mood mood) {
        log.info("createReply called for postId={}", postId);

        CodelabPost post = codelabPostRepository.findById(postId)
                .orElseThrow(() -> NotFoundException.postNotFound(postId));

        getAccessibleDiscussionContext(post.getClassGroup().getId(), post.getCodelab().getId());
        User author = userService.getCurrentUser();

        CodelabPostReply created = codelabPostReplyRepository.save(
                new CodelabPostReply(post, author, content, mood));

        log.info("New reply {} created", created.getId());
        return created;
    }

    /** The threads on a codelab within a class, oldest first. */
    @CoachOrStudent
    public List<PostThread> getDiscussion(UUID classGroupId, UUID codelabId) {
        log.info("getDiscussion called for classGroupId={} and codelabId={}", classGroupId, codelabId);

        getAccessibleDiscussionContext(classGroupId, codelabId);

        List<CodelabPost> posts = codelabPostRepository.findAllByClassGroupIdAndCodelabIdWithAuthor(classGroupId, codelabId);
        Map<UUID, List<CodelabPostReply>> repliesByPostId = codelabPostReplyRepository
                .findAllByClassGroupIdAndCodelabIdWithAuthor(classGroupId, codelabId)
                .stream()
                .collect(Collectors.groupingBy(reply -> reply.getPost().getId()));

        return posts.stream()
                .map(post -> new PostThread(post, repliesByPostId.getOrDefault(post.getId(), List.of())))
                .toList();
    }

    /**
     * Checks that the class exists, that the caller may access it, and that the codelab exists and is part of
     * the class's course. Returns the class and codelab, so callers don't fetch them again.
     */
    private DiscussionContext getAccessibleDiscussionContext(UUID classGroupId, UUID codelabId) {
        ClassGroup classGroup = classGroupService.getClassGroupById(classGroupId);
        enrollmentService.assertCanAccessClassGroup(classGroupId);
        Codelab codelab = codelabService.getCodelabOfClass(classGroupId, codelabId);

        return new DiscussionContext(classGroup, codelab);
    }

    /** Where a discussion takes place: one codelab within one class. */
    private record DiscussionContext(ClassGroup classGroup, Codelab codelab) {
    }
}
