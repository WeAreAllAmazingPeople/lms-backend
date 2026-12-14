package be.winx.lms_backend.post.domain;

import be.winx.lms_backend.user.domain.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A reply to a {@link CodelabPost}. Replies are one level deep: a reply has no replies of its own
 * (see docs/domain-rules.md §8).
 */
@Entity
@Table(name = "codelab_post_replies")
public class CodelabPostReply {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id")
    private CodelabPost post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(nullable = false, length = 1000)
    private String content;

    @Enumerated(EnumType.STRING)
    private Mood mood;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected CodelabPostReply() {
    }

    public CodelabPostReply(CodelabPost post, User author, String content, Mood mood) {
        if (post == null) throw new IllegalArgumentException("The provided post cannot be null.");
        if (author == null) throw new IllegalArgumentException("The provided author cannot be null.");

        this.post = post;
        this.author = author;
        this.content = content;
        this.mood = mood;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public CodelabPost getPost() {
        return post;
    }

    public User getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    public Mood getMood() {
        return mood;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
