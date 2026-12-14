package be.winx.lms_backend.post.repository;

import be.winx.lms_backend.post.domain.CodelabPostReply;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CodelabPostReplyRepository extends JpaRepository<CodelabPostReply, UUID> {

    /**
     * All replies to the posts on a codelab within a class, oldest first, with their author already
     * loaded. One query for the whole discussion, instead of one query per post.
     */
    @Query("""
            select r
            from CodelabPostReply r
            join fetch r.author
            where r.post.classGroup.id = :classGroupId
              and r.post.codelab.id = :codelabId
            order by r.createdAt, r.id
            """)
    List<CodelabPostReply> findAllByClassGroupIdAndCodelabIdWithAuthor(UUID classGroupId, UUID codelabId);
}
