package be.winx.lms_backend.post.api;

import be.winx.lms_backend.post.api.dto.CodelabPostReplyDto;
import be.winx.lms_backend.post.domain.requests.PostContentRequest;
import be.winx.lms_backend.post.service.PostService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Replies to a post (CDD-2). A post id is unique, so the class and codelab are not part of the URL:
 * they are read from the post itself.
 */
@RestController
@RequestMapping(path = "/api/posts/{postId}/replies")
public class PostReplyController {

    private static final Logger log = LoggerFactory.getLogger(PostReplyController.class);

    private final PostService postService;
    private final PostMapper postMapper;

    public PostReplyController(PostService postService, PostMapper postMapper) {
        this.postService = postService;
        this.postMapper = postMapper;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public CodelabPostReplyDto createReply(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable UUID postId,
                                           @RequestBody @Valid PostContentRequest request) {
        log.info("POST /api/posts/{}/replies called by keycloakId={}", postId, jwt.getSubject());
        UUID userKeycloakId = UUID.fromString(jwt.getSubject());
        return postMapper.toDto(postService.createReply(userKeycloakId, postId, request.content(), request.mood()));
    }
}
