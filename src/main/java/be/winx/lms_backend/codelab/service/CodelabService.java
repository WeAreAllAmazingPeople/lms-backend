package be.winx.lms_backend.codelab.service;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelabId;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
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
    public Codelab createCodelab(@NotBlank String name, @NotBlank String description, @Nullable String url, @Nullable UUID submoduleId) {
        log.info("createCodelab called for submoduleId {}", submoduleId);

        Codelab created = codelabRepository.save(new Codelab(name, description, url));
        if (submoduleId != null) {
            linkCodelabToSubmodule(submoduleId, created.getId());
        }
        log.info("New Codelab {} created", created.getId());
        return created;
    }

    @Transactional
    public void linkCodelabToSubmodule(@Nullable UUID submoduleId, UUID codelabId) {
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

    public Codelab getCodelab(UUID codelabId) {
        log.info("getCodelab called for codelabId {}", codelabId);
        return codelabRepository.findById(codelabId)
                .orElseThrow(() -> NotFoundException.codelabNotFound(codelabId));
    }

    public List<Codelab> getAllCodelabs() {
        log.info("getAllCodelabs called");
        return codelabRepository.findAllByOrderByNameAsc();
    }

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
    public List<Codelab> getCodelabsForCourseSubmodule(UUID userKeycloakId, UUID courseId, UUID submoduleId) {
        log.info("getCodelabsForCourseSubmodule called for keycloakId={}, courseId={} and submoduleId={}",
                userKeycloakId, courseId, submoduleId);

        submoduleService.getSubmoduleForCourse(userKeycloakId, courseId, submoduleId);

        return codelabRepository.findAllBySubmoduleIdOrderByPosition(submoduleId);
    }

    public List<Codelab> getCodelabsForCourse(UUID userKeycloakId, UUID courseId) {
        log.info("getCodelabsForCourse called for keycloakId={} and courseId={}", userKeycloakId, courseId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(userKeycloakId, courseId);

        return codelabRepository.findAllByCourseIdOrderByName(courseId);
    }

    @Transactional
    public void unlinkCodelabFromSubmodule(UUID submoduleId, UUID codelabId) {
        log.info("unlinkCodelabFromSubmodule called for Submodule {} and Codelab {}", submoduleId, codelabId);

        submoduleService.getSubmodule(submoduleId);
        getCodelab(codelabId);

        submoduleCodelabRepository.deleteById(new SubmoduleCodelabId(submoduleId, codelabId));
    }

    @Transactional
    public Codelab updateCodelab(UUID codelabId, String name, String description, String url) {
        log.info("updateCodelab called for codelabId {}", codelabId);
        Codelab codelab = getCodelab(codelabId);
        codelab.update(name, description, url);

        log.info("Codelab {} updated", codelabId);
        return codelab;
    }

    public Codelab getCodelabByIdForCourse(UUID userKeycloakId, UUID courseId, UUID codelabId) {
        log.info("getCodelabByIdForCourse called for keycloakId={}, codelabId={} and courseId={}", userKeycloakId, codelabId, courseId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(userKeycloakId, courseId);
        if (!codelabRepository.existsByIdAndCourseId(codelabId, courseId)) {
            throw NotFoundException.codelabNotFound(codelabId);
        }

        return getCodelab(codelabId);
    }

    public void assertCodelabPartOfClass(UUID classGroupId, UUID codelabId) {
        log.info("assertCodelabPartOfClass called for classGroupId={} and codelabId={}", classGroupId, codelabId);

        if (!codelabRepository.existsByIdAndClassGroupId(codelabId, classGroupId)) {
            throw NotFoundException.codelabNotFound(codelabId);
        }
    }
}
