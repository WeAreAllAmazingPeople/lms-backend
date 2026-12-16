package be.winx.lms_backend.post.service;

import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.security.ServiceCall;
import be.winx.lms_backend.common.security.ServiceGuardsTestConfig;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.post.repository.CodelabPostReplyRepository;
import be.winx.lms_backend.post.repository.CodelabPostRepository;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;
import java.util.stream.Stream;

import static be.winx.lms_backend.common.security.Callers.assertDenied;
import static be.winx.lms_backend.common.security.Callers.assertRejected;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The guards on {@link PostService}: who may call each method and which arguments it refuses.
 * Each method is called by the closest role that may not call it; the roles that may call it are covered by
 * the service unit tests and the E2E tests. See {@link ServiceGuardsTestConfig}.
 */
@SpringJUnitConfig({ServiceGuardsTestConfig.class, PostService.class})
class PostServiceGuardsTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private PostService postService;

    @MockitoBean
    private CodelabPostRepository codelabPostRepository;

    @MockitoBean
    private CodelabPostReplyRepository codelabPostReplyRepository;

    @MockitoBean
    private CodelabService codelabService;

    @MockitoBean
    private EnrollmentService enrollmentService;

    @MockitoBean
    private ClassGroupService classGroupService;

    @MockitoBean
    private UserService userService;

    @AfterEach
    void serviceDidNothing() {
        verifyNoInteractions(codelabPostRepository, codelabPostReplyRepository, codelabService, enrollmentService, classGroupService, userService);
    }

    static Stream<Arguments> deniedCalls() {
        return Stream.of(
                denied("createPost", "ADMIN", s -> s.createPost(ID, ID, "How do streams work?", null)),
                denied("createReply", "ADMIN", s -> s.createReply(ID, "Like this.", null)),
                denied("getDiscussion", "ADMIN", s -> s.getDiscussion(ID, ID))
        );
    }

    @ParameterizedTest(name = "{0} as {1}")
    @MethodSource("deniedCalls")
    void callIsDenied(String method, String role, ServiceCall<PostService> call) {
        assertDenied(postService, role, call);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                invalid("createPost", "content", s -> s.createPost(ID, ID, " ", null)),
                invalid("createReply", "content", s -> s.createReply(ID, "a".repeat(1001), null))
        );
    }

    @ParameterizedTest(name = "{0} with invalid {1}")
    @MethodSource("invalidCalls")
    void invalidCallIsRejected(String method, String parameter, ServiceCall<PostService> call) {
        assertRejected(postService, "STUDENT", call, parameter);
    }

    private static Arguments denied(String method, String role, ServiceCall<PostService> call) {
        return Arguments.of(method, role, call);
    }

    private static Arguments invalid(String method, String parameter, ServiceCall<PostService> call) {
        return Arguments.of(method, parameter, call);
    }
}
