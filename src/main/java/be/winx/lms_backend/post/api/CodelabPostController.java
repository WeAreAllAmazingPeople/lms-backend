package be.winx.lms_backend.post.api;

import be.winx.lms_backend.post.api.dto.CodelabPostDto;
import be.winx.lms_backend.post.domain.requests.PostContentRequest;
import be.winx.lms_backend.post.service.PostService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * The discussion on a codelab within a class (CDD-2): its posts, each with their replies.
 */
@RestController
@RequestMapping(path = "/api/class-groups/{classGroupId}/codelabs/{codelabId}/posts")
public class CodelabPostController {

    private static final Logger log = LoggerFactory.getLogger(CodelabPostController.class);

    private final PostService postService;
    private final PostMapper postMapper;

    public CodelabPostController(PostService postService, PostMapper postMapper) {
        this.postService = postService;
        this.postMapper = postMapper;
    }

    @GetMapping
    public List<CodelabPostDto> getDiscussion(@PathVariable UUID classGroupId,
                                              @PathVariable UUID codelabId) {
        log.info("GET /api/class-groups/{}/codelabs/{}/posts called", classGroupId, codelabId);
        return postMapper.toDto(postService.getDiscussion(classGroupId, codelabId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CodelabPostDto createPost(@PathVariable UUID classGroupId,
                                     @PathVariable UUID codelabId,
                                     @RequestBody @Valid PostContentRequest request) {
        log.info("POST /api/class-groups/{}/codelabs/{}/posts called", classGroupId, codelabId);
        return postMapper.toDto(postService.createPost(classGroupId, codelabId, request.content(), request.mood()));
    }
}
