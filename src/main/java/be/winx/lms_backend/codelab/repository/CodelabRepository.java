package be.winx.lms_backend.codelab.repository;

import be.winx.lms_backend.codelab.domain.Codelab;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CodelabRepository extends JpaRepository<Codelab, UUID> {
    List<Codelab> findAllByOrderByNameAsc();

    @Query("""
            select sc.codelab
            from SubmoduleCodelab sc
            where sc.submodule.id = :submoduleId
            order by sc.position
            """)
    List<Codelab> findAllBySubmoduleIdOrderByPosition(UUID submoduleId);

    @Query("""
            select c
            from Codelab c
            where exists (
                select 1
                from SubmoduleCodelab sc
                join ModuleSubmodule ms on ms.submodule = sc.submodule
                join CourseModule cm on cm.module = ms.module
                where sc.codelab = c
                  and cm.course.id = :courseId
            )
            order by c.name
            """)
    List<Codelab> findAllByCourseIdOrderByName(UUID courseId);

    @Query("""
            select count(sc) > 0
            from SubmoduleCodelab sc
            join ModuleSubmodule ms on ms.submodule = sc.submodule
            join CourseModule cm on cm.module = ms.module
            where sc.codelab.id = :codelabId
              and cm.course.id = :courseId
            """)
    boolean existsByIdAndCourseId(UUID codelabId, UUID courseId);

    @Query("""
            select count(sc) > 0
            from SubmoduleCodelab sc
            join ModuleSubmodule ms on ms.submodule = sc.submodule
            join CourseModule cm on cm.module = ms.module
            join ClassGroup cg on cg.course = cm.course
            where sc.codelab.id = :codelabId
              and cg.id = :classGroupId
            """)
    boolean existsByIdAndClassGroupId(UUID codelabId, UUID classGroupId);
}
