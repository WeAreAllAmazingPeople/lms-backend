package be.winx.lms_backend.progress.domain;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * The status one student has for one codelab (PRO-1, see docs/domain-rules.md §6).
 * Not linked to a class or course: the same codelab has the same status everywhere it is used.
 */
@Entity
@Table(name = "codelab_progress")
public class CodelabProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", updatable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codelab_id", updatable = false)
    private Codelab codelab;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProgressStatus status;

    @Column(nullable = false)
    private Instant updatedAt;

    protected CodelabProgress() {
    }

    public CodelabProgress(User student, Codelab codelab, ProgressStatus status) {
        if (student == null) throw new IllegalArgumentException("The provided student cannot be null.");
        if (codelab == null) throw new IllegalArgumentException("The provided codelab cannot be null.");
        if (!student.hasRole(Role.STUDENT)) throw new IllegalArgumentException("The provided user is not a student.");

        this.student = student;
        this.codelab = codelab;
        changeStatus(status);
    }

    public void changeStatus(ProgressStatus status) {
        if (status == null) throw new IllegalArgumentException("The provided status cannot be null.");

        this.status = status;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public User getStudent() {
        return student;
    }

    public Codelab getCodelab() {
        return codelab;
    }

    public ProgressStatus getStatus() {
        return status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
