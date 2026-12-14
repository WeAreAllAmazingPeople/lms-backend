package be.winx.lms_backend.post.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;
import be.winx.lms_backend.post.domain.Mood;
import be.winx.lms_backend.post.repository.CodelabPostReplyRepository;
import be.winx.lms_backend.post.repository.CodelabPostRepository;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The discussion on a codelab within a class: posts and their replies (CDD-2, see docs/domain-rules.md §8).
 */
@Service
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

    @Transactional
    public CodelabPost createPost(UUID userKeycloakId, UUID classGroupId, UUID codelabId, String content, Mood mood) {
        log.info("createPost called by keycloakId={} for classGroupId={} and codelabId={}", userKeycloakId, classGroupId, codelabId);

        DiscussionContext context = getAccessibleDiscussionContext(userKeycloakId, classGroupId, codelabId);
        User author = userService.getUserByKeycloakId(userKeycloakId);

        CodelabPost created = codelabPostRepository.save(
                new CodelabPost(context.classGroup(), context.codelab(), author, content, mood));

        log.info("New post {} created", created.getId());
        return created;
    }

    @Transactional
    public CodelabPostReply createReply(UUID userKeycloakId, UUID postId, String content, Mood mood) {
        log.info("createReply called by keycloakId={} for postId={}", userKeycloakId, postId);

        CodelabPost post = codelabPostRepository.findById(postId)
                .orElseThrow(() -> NotFoundException.postNotFound(postId));

        getAccessibleDiscussionContext(userKeycloakId, post.getClassGroup().getId(), post.getCodelab().getId());
        User author = userService.getUserByKeycloakId(userKeycloakId);

        CodelabPostReply created = codelabPostReplyRepository.save(
                new CodelabPostReply(post, author, content, mood));

        log.info("New reply {} created", created.getId());
        return created;
    }

    public List<PostThread> getDiscussion(UUID userKeycloakId, UUID classGroupId, UUID codelabId) {
        log.info("getDiscussion called by keycloakId={} for classGroupId={} and codelabId={}", userKeycloakId, classGroupId, codelabId);

        getAccessibleDiscussionContext(userKeycloakId, classGroupId, codelabId);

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
     * Checks that the class and codelab exist, that the user may access the class, and that the codelab
     * is part of the class's course. Returns the class and codelab, so callers don't fetch them again.
     */
    private DiscussionContext getAccessibleDiscussionContext(UUID userKeycloakId, UUID classGroupId, UUID codelabId) {
        ClassGroup classGroup = classGroupService.getClassGroupById(classGroupId);
        Codelab codelab = codelabService.getCodelab(codelabId);
        enrollmentService.assertCanAccessClassGroup(userKeycloakId, classGroupId);
        codelabService.assertCodelabPartOfClass(classGroupId, codelabId);

        return new DiscussionContext(classGroup, codelab);
    }

    /** Where a discussion takes place: one codelab within one class. */
    private record DiscussionContext(ClassGroup classGroup, Codelab codelab) {
    }
}
