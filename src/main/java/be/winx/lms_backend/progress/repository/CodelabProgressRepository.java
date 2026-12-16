package be.winx.lms_backend.progress.repository;

import be.winx.lms_backend.progress.domain.CodelabProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CodelabProgressRepository extends JpaRepository<CodelabProgress, UUID> {

    /**
     * The stored progress of a student on a codelab, or empty if the student never picked a
     * status (which means NOT_STARTED).
     */
    Optional<CodelabProgress> findByStudentIdAndCodelabId(UUID studentId, UUID codelabId);

    /**
     * Every module → submodule → codelab path of a course, with the student's status on each codelab.
     * Left joins keep empty modules and submodules (see {@link CourseProgressRow}). The rows follow the
     * order of the course: modules, then submodules, then codelabs by their position.
     */
    @Query("""
            select new be.winx.lms_backend.progress.repository.CourseProgressRow(
                cm.module.id, ms.submodule.id, sc.codelab.id, p.status)
            from CourseModule cm
            left join ModuleSubmodule ms on ms.module = cm.module
            left join SubmoduleCodelab sc on sc.submodule = ms.submodule
            left join CodelabProgress p on p.codelab = sc.codelab and p.student.id = :studentId
            where cm.course.id = :courseId
            order by cm.position, ms.position, sc.position
            """)
    List<CourseProgressRow> findCourseProgressRows(UUID courseId, UUID studentId);
}
