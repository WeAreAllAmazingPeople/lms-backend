package be.winx.lms_backend.enrollment.repository;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.enrollment.domain.Enrollment;
import be.winx.lms_backend.user.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    boolean existsByStudentIdAndClassGroupId(UUID studentId, UUID classGroupId);

    boolean existsByStudentIdAndClassGroupCourseId(UUID studentId, UUID courseId);

    @Query("select e.student from Enrollment e where e.classGroup.id = :classGroupId order by e.student.displayName")
    List<User> findStudentsByClassGroupId(@Param("classGroupId") UUID classGroupId);

    @Query("select e.classGroup from Enrollment e where e.student.id = :studentId order by e.classGroup.name")
    List<ClassGroup> findClassGroupsByStudentId(@Param("studentId") UUID studentId);
}