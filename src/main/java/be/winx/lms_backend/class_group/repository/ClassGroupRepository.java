package be.winx.lms_backend.class_group.repository;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, UUID> {
    boolean existsByName(String name);

    List<ClassGroup> findAllByCourseIdOrderByName(UUID courseId);

    @Query("""
            select e.classGroup
            from Enrollment e
            where e.student.id = :studentId
              and e.classGroup.course.id = :courseId
            order by e.classGroup.name
            """)
    List<ClassGroup> findAllByStudentIdAndCourseIdOrderByName(@Param("studentId") UUID studentId,
                                                              @Param("courseId") UUID courseId);

    /**
     * The classes that follow a codelab: those whose course contains it through
     * course → module → sub-module → codelab (the same path as {@code CodelabRepository#existsByIdAndClassGroupId}).
     * A codelab in two sub-modules of the same course gives each class only once, thanks to {@code exists}.
     */
    @Query("""
            select cg
            from ClassGroup cg
            where exists (
                select 1
                from SubmoduleCodelab sc
                join ModuleSubmodule ms on ms.submodule = sc.submodule
                join CourseModule cm on cm.module = ms.module
                where sc.codelab.id = :codelabId
                  and cm.course = cg.course)
            order by cg.name
            """)
    List<ClassGroup> findAllFollowingCodelabOrderByName(@Param("codelabId") UUID codelabId);

    List<ClassGroup> findAllByCoachesIdOrderByName(UUID coachId);
}
