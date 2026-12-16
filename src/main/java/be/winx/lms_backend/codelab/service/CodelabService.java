package be.winx.lms_backend.codelab.service;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelabId;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.common.security.CoachOnly;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Service
@Validated
@Transactional(readOnly = true)
public class CodelabService {

    private static final Logger log = LoggerFactory.getLogger(CodelabService.class);

    private final CodelabRepository codelabRepository;
    private final SubmoduleCodelabRepository submoduleCodelabRepository;
    private final SubmoduleService submoduleService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public CodelabService(CodelabRepository codelabRepository,
                          SubmoduleCodelabRepository submoduleCodelabRepository,
                          SubmoduleService submoduleService,
                          CourseService courseService,
                          EnrollmentService enrollmentService) {
        this.codelabRepository = codelabRepository;
        this.submoduleCodelabRepository = submoduleCodelabRepository;
        this.submoduleService = submoduleService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }


    @Transactional
    @CoachOnly
    public Codelab createCodelab(@NotBlank @Size(max = 255) String name,
                                 @NotBlank @Size(max = 1000) String description,
                                 @Nullable @Size(max = 255) String url,
                                 @Nullable UUID submoduleId) {
        log.info("createCodelab called for submoduleId {}", submoduleId);

        Codelab created = codelabRepository.save(new Codelab(name, description, url));
        if (submoduleId != null) {
            linkCodelabToSubmodule(submoduleId, created.getId());
        }
        log.info("New Codelab {} created", created.getId());
        return created;
    }

    @Transactional
    @CoachOnly
    public void linkCodelabToSubmodule(UUID submoduleId, UUID codelabId) {
        log.info("linkCodelabToSubmodule called for SubmoduleId {} and CodelabId {}", submoduleId, codelabId);

        Submodule submodule = submoduleService.getSubmodule(submoduleId);
        Codelab codelab = getCodelab(codelabId);

        if (submoduleCodelabRepository.existsById(new SubmoduleCodelabId(submoduleId, codelabId))) {
            log.info("Codelab {} is already linked to submodule {}", codelabId, submoduleId);
            return;
        }

        int position = submoduleCodelabRepository.findNextPositionForSubmodule(submoduleId);
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, codelab, position));
        log.info("Codelab {} linked to submodules {} at position {}", codelabId, submoduleId, position);
    }

    /** A codelab from the library, linked or not. Coaches only: students see codelabs through their courses. */
    @CoachOnly
    public Codelab getCodelab(UUID codelabId) {
        log.info("getCodelab called for codelabId {}", codelabId);
        return findCodelab(codelabId);
    }

    @CoachOnly
    public List<Codelab> getAllCodelabs() {
        log.info("getAllCodelabs called");
        return codelabRepository.findAllByOrderByNameAsc();
    }

    @CoachOnly
    public List<Codelab> getCodelabsForSubmodule(UUID submoduleId) {
        log.info("getCodelabsForSubmodule called for submoduleId {}", submoduleId);

        submoduleService.getSubmodule(submoduleId);

        return codelabRepository.findAllBySubmoduleIdOrderByPosition(submoduleId);
    }

    /**
     * The codelabs of one submodule of a course, in the order of that submodule.
     * A submodule that is not part of this course is reported as not found, so a student cannot
     * read codelabs of other courses.
     */
    @CoachOrStudent
    public List<Codelab> getCodelabsForCourseSubmodule(UUID courseId, UUID submoduleId) {
        log.info("getCodelabsForCourseSubmodule called for courseId={} and submoduleId={}", courseId, submoduleId);

        submoduleService.getSubmoduleForCourse(courseId, submoduleId);

        return codelabRepository.findAllBySubmoduleIdOrderByPosition(submoduleId);
    }

    /** All distinct codelabs of a course, by name, if the caller may see the course. */
    @CoachOrStudent
    public List<Codelab> getCodelabsForCourse(UUID courseId) {
        log.info("getCodelabsForCourse called for courseId={}", courseId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);

        return codelabRepository.findAllByCourseIdOrderByName(courseId);
    }

    @Transactional
    @CoachOnly
    public void unlinkCodelabFromSubmodule(UUID submoduleId, UUID codelabId) {
        log.info("unlinkCodelabFromSubmodule called for Submodule {} and Codelab {}", submoduleId, codelabId);

        submoduleService.getSubmodule(submoduleId);
        getCodelab(codelabId);

        submoduleCodelabRepository.deleteById(new SubmoduleCodelabId(submoduleId, codelabId));
    }

    @Transactional
    @CoachOnly
    public Codelab updateCodelab(UUID codelabId,
                                 @NotBlank @Size(max = 255) String name,
                                 @NotBlank @Size(max = 1000) String description,
                                 @Nullable @Size(max = 255) String url) {
        log.info("updateCodelab called for codelabId {}", codelabId);
        Codelab codelab = getCodelab(codelabId);
        codelab.update(name, description, url);

        log.info("Codelab {} updated", codelabId);
        return codelab;
    }

    /** One codelab of a course, if the caller may see the course; a codelab outside the course is not found. */
    @CoachOrStudent
    public Codelab getCodelabByIdForCourse(UUID courseId, UUID codelabId) {
        log.info("getCodelabByIdForCourse called for codelabId={} and courseId={}", codelabId, courseId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);
        if (!codelabRepository.existsByIdAndCourseId(codelabId, courseId)) {
            throw NotFoundException.codelabNotFound(codelabId);
        }

        return findCodelab(codelabId);
    }

    /**
     * A codelab that is part of the course of a class: where its discussion takes place (CDD-2).
     * Does <b>not</b> check that the caller may access the class: callers do that first.
     *
     * @throws NotFoundException when the codelab does not exist or is not part of the class's course
     */
    @CoachOrStudent
    public Codelab getCodelabOfClass(UUID classGroupId, UUID codelabId) {
        log.info("getCodelabOfClass called for classGroupId={} and codelabId={}", classGroupId, codelabId);

        Codelab codelab = findCodelab(codelabId);
        if (!codelabRepository.existsByIdAndClassGroupId(codelabId, classGroupId)) {
            throw NotFoundException.codelabNotFound(codelabId);
        }
        return codelab;
    }

    private Codelab findCodelab(UUID codelabId) {
        return codelabRepository.findById(codelabId)
                .orElseThrow(() -> NotFoundException.codelabNotFound(codelabId));
    }
}
