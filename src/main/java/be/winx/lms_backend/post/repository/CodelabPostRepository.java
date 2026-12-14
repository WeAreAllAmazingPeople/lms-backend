package be.winx.lms_backend.post.repository;

import be.winx.lms_backend.post.domain.CodelabPost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CodelabPostRepository extends JpaRepository<CodelabPost, UUID> {

    /**
     * All posts on a codelab within a class, oldest first, with their author already loaded.
     */
    @Query("""
            select p
            from CodelabPost p
            join fetch p.author
            where p.classGroup.id = :classGroupId
              and p.codelab.id = :codelabId
            order by p.createdAt, p.id
            """)
    List<CodelabPost> findAllByClassGroupIdAndCodelabIdWithAuthor(UUID classGroupId, UUID codelabId);
}
