package be.winx.lms_backend.course.repository;

import be.winx.lms_backend.course.domain.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID> {
    List<Course> findAllByOrderByNameAsc();

    /** The courses linked to a class the student is enrolled in, each once, sorted by name. */
    @Query("""
            select c from Course c
            where exists (
                select 1 from Enrollment e
                where e.student.id = :studentId
                  and e.classGroup.course = c
            )
            order by c.name
            """)
    List<Course> findAllForStudentOrderByName(UUID studentId);
}
