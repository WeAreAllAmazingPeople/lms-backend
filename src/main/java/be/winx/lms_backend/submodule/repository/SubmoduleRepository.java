package be.winx.lms_backend.submodule.repository;

import be.winx.lms_backend.submodule.domain.Submodule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubmoduleRepository extends JpaRepository<Submodule, UUID> {

    List<Submodule> findAllByOrderByNameAsc();

    @Query("""
            select ms.submodule
            from ModuleSubmodule ms
            where ms.module.id = :moduleId
            order by ms.position
            """)
    List<Submodule> findAllByModuleIdOrderByPosition(UUID moduleId);

    @Query("""
            select s
            from Submodule s
            where exists (
                select 1
                from ModuleSubmodule ms
                join CourseModule cm on cm.module = ms.module
                where ms.submodule = s
                  and cm.course.id = :courseId
            )
            order by s.name
            """)
    List<Submodule> findAllByCourseIdOrderByName(UUID courseId);

    /** The submodule, only if it is linked to a module of the given course. */
    @Query("""
            select s
            from Submodule s
            where s.id = :submoduleId
              and exists (
                select 1
                from ModuleSubmodule ms
                join CourseModule cm on cm.module = ms.module
                where ms.submodule = s
                  and cm.course.id = :courseId
              )
            """)
    Optional<Submodule> findByIdAndCourseId(UUID submoduleId, UUID courseId);
}
