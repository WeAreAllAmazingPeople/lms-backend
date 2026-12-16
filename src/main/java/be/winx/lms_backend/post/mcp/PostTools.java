package be.winx.lms_backend.post.mcp;

import be.winx.lms_backend.post.api.PostMapper;
import be.winx.lms_backend.post.api.dto.CodelabPostDto;
import be.winx.lms_backend.post.api.dto.CodelabPostReplyDto;
import be.winx.lms_backend.post.domain.Mood;
import be.winx.lms_backend.post.service.PostService;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * MCP tools for the discussion of a codelab within a class: the AI-assistant counterpart of
 * {@code CodelabPostController} and {@code PostReplyController}.
 * <p>
 * Thin, like the controllers: log, call {@link PostService}, map to the existing DTO. There is deliberately
 * <b>no role check or validation here</b>: {@link PostService} decides who may read and write in a class and
 * which content it accepts, for REST and MCP alike. When it refuses, it throws, and {@code McpToolErrorHandling}
 * turns the exception into a tool error with our usual list of {@code ErrorResponse}.
 */
@Component
public class PostTools {

    private static final Logger log = LoggerFactory.getLogger(PostTools.class);

    private static final String MOOD_DESCRIPTION = "Optional: how the author feels about the codelab, one of "
            + "HAPPY, NEUTRAL, CONFUSED, FRUSTRATED, STUCK, SURPRISED, SAD or CELEBRATING.";

    private final PostService postService;
    private final PostMapper postMapper;

    public PostTools(PostService postService, PostMapper postMapper) {
        this.postService = postService;
        this.postMapper = postMapper;
    }

    @McpTool(name = "get_codelab_discussion",
            title = "Read the discussion of a codelab",
            description = "Read the discussion of a codelab within a class: its posts, oldest first, each with its "
                    + "replies, oldest first. Coaches may read every class, students only the classes they are "
                    + "enrolled in. The codelab must be part of the class's course. Returns for each post and reply "
                    + "its id, author (id, display name, role), content, mood and creation time.",
            annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public List<CodelabPostDto> getCodelabDiscussion(
            @McpToolParam(description = "The id (UUID) of the class, as returned by list_my_class_groups or "
                    + "list_course_class_groups.", required = true)
            UUID classGroupId,
            @McpToolParam(description = "The id (UUID) of the codelab, as returned by list_course_codelabs.",
                    required = true)
            UUID codelabId) {
        log.info("MCP get_codelab_discussion called for classGroupId={} and codelabId={}", classGroupId, codelabId);
        return postMapper.toDto(postService.getDiscussion(classGroupId, codelabId));
    }

    @McpTool(name = "create_codelab_post",
            title = "Post in the discussion of a codelab",
            description = "Start a new thread in the discussion of a codelab within a class, as the caller. "
                    + "Coaches may post in every class, students only in the classes they are enrolled in. The "
                    + "codelab must be part of the class's course. To answer an existing post, use reply_to_post "
                    + "instead. Every call creates a new post. Returns the new post.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public CodelabPostDto createCodelabPost(
            @McpToolParam(description = "The id (UUID) of the class, as returned by list_my_class_groups or "
                    + "list_course_class_groups.", required = true)
            UUID classGroupId,
            @McpToolParam(description = "The id (UUID) of the codelab, as returned by list_course_codelabs.",
                    required = true)
            UUID codelabId,
            @McpToolParam(description = "The text of the post, at most 1000 characters.", required = true)
            String content,
            @McpToolParam(description = MOOD_DESCRIPTION, required = false)
            @Nullable Mood mood) {
        log.info("MCP create_codelab_post called for classGroupId={} and codelabId={}", classGroupId, codelabId);
        return postMapper.toDto(postService.createPost(classGroupId, codelabId, content, mood));
    }

    @McpTool(name = "reply_to_post",
            title = "Reply to a post",
            description = "Reply to a post in the discussion of a codelab, as the caller. Coaches may reply in every "
                    + "class, students only in the classes they are enrolled in. Every call creates a new reply. "
                    + "Returns the new reply.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public CodelabPostReplyDto replyToPost(
            @McpToolParam(description = "The id (UUID) of the post, as returned by get_codelab_discussion.",
                    required = true)
            UUID postId,
            @McpToolParam(description = "The text of the reply, at most 1000 characters.", required = true)
            String content,
            @McpToolParam(description = MOOD_DESCRIPTION, required = false)
            @Nullable Mood mood) {
        log.info("MCP reply_to_post called for postId={}", postId);
        return postMapper.toDto(postService.createReply(postId, content, mood));
    }
}
