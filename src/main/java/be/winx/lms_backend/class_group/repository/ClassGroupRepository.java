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
}
