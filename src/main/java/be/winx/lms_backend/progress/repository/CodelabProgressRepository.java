package be.winx.lms_backend.progress.repository;

import be.winx.lms_backend.progress.domain.CodelabProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CodelabProgressRepository extends JpaRepository<CodelabProgress, UUID> {

    /**
     * The stored progress of a student on a codelab, or empty if the student never picked a
     * status (which means NOT_STARTED).
     */
    Optional<CodelabProgress> findByStudentIdAndCodelabId(UUID studentId, UUID codelabId);
}
