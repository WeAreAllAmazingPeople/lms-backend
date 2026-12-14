package be.winx.lms_backend.post.domain;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.user.domain.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A post that starts a thread on a codelab within one class (CDD-2, see docs/domain-rules.md §8).
 */
@Entity
@Table(name = "codelab_posts")
public class CodelabPost {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_group_id")
    private ClassGroup classGroup;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codelab_id")
    private Codelab codelab;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(nullable = false, length = 1000)
    private String content;

    @Enumerated(EnumType.STRING)
    private Mood mood;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected CodelabPost() {
    }

    public CodelabPost(ClassGroup classGroup, Codelab codelab, User author, String content, Mood mood) {
        if (classGroup == null) throw new IllegalArgumentException("The provided classGroup cannot be null.");
        if (codelab == null) throw new IllegalArgumentException("The provided codelab cannot be null.");
        if (author == null) throw new IllegalArgumentException("The provided author cannot be null.");

        this.classGroup = classGroup;
        this.codelab = codelab;
        this.author = author;
        this.content = content;
        this.mood = mood;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public ClassGroup getClassGroup() {
        return classGroup;
    }

    public Codelab getCodelab() {
        return codelab;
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
