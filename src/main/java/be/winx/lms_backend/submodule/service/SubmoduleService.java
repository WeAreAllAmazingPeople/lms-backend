package be.winx.lms_backend.submodule.service;

import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.common.security.CoachOnly;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.service.ModuleService;
import be.winx.lms_backend.submodule.domain.ModuleSubmodule;
import be.winx.lms_backend.submodule.domain.ModuleSubmoduleId;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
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
public class SubmoduleService {

    private static final Logger log = LoggerFactory.getLogger(SubmoduleService.class);

    private final SubmoduleRepository submoduleRepository;
    private final ModuleSubmoduleRepository moduleSubmoduleRepository;
    private final ModuleService moduleService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public SubmoduleService(SubmoduleRepository submoduleRepository,
                            ModuleSubmoduleRepository moduleSubmoduleRepository,
                            ModuleService moduleService,
                            CourseService courseService,
                            EnrollmentService enrollmentService) {

        this.submoduleRepository = submoduleRepository;
        this.moduleSubmoduleRepository = moduleSubmoduleRepository;
        this.moduleService = moduleService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    @Transactional
    @CoachOnly
    public Submodule createSubmodule(@NotBlank @Size(max = 255) String name, @Nullable UUID moduleId) {
        log.info("createSubmodule called for moduleId {}", moduleId);

        Submodule created = submoduleRepository.save(new Submodule(name));
        if (moduleId != null) {
            linkSubmoduleToModule(moduleId, created.getId());
        }

        log.info("New submodule {} created", created.getId());
        return created;
    }

    /** Renames a submodule; the new name shows in every module it is linked to. */
    @Transactional
    @CoachOnly
    public Submodule renameSubmodule(UUID submoduleId, @NotBlank @Size(max = 255) String name) {
        log.info("renameSubmodule called for submoduleId {}", submoduleId);

        Submodule submodule = getSubmodule(submoduleId);
        submodule.rename(name);

        log.info("Submodule {} renamed", submoduleId);
        return submodule;
    }

    @CoachOnly
    public Submodule getSubmodule(UUID submoduleId) {
        log.info("getSubmodule called for submoduleId {}", submoduleId);
        return submoduleRepository.findById(submoduleId)
                .orElseThrow(() -> NotFoundException.submoduleNotFound(submoduleId));
    }

    @CoachOnly
    public List<Submodule> getAllSubmodules() {
        log.info("getAllSubmodules called");
        return submoduleRepository.findAllByOrderByNameAsc();
    }

    @CoachOnly
    public List<Submodule> getSubmodulesForModule(UUID moduleId) {
        log.info("getSubmodulesForModule called for moduleId {}", moduleId);

        moduleService.getModule(moduleId);

        return submoduleRepository.findAllByModuleIdOrderByPosition(moduleId);
    }

    /**
     * The submodules of one module of a course, in the order of that module. A module that is not
     * part of this course is reported as not found, so a student cannot read other courses.
     */
    @CoachOrStudent
    public List<Submodule> getSubmodulesForCourseModule(UUID courseId, UUID moduleId) {
        log.info("getSubmodulesForCourseModule called for courseId={} and moduleId={}", courseId, moduleId);

        moduleService.getModuleForCourse(courseId, moduleId);

        return submoduleRepository.findAllByModuleIdOrderByPosition(moduleId);
    }

    /** All distinct submodules of a course, by name, if the caller may see the course. */
    @CoachOrStudent
    public List<Submodule> getSubmodulesForCourse(UUID courseId) {
        log.info("getSubmodulesForCourse called for courseId={}", courseId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);

        return submoduleRepository.findAllByCourseIdOrderByName(courseId);
    }

    @Transactional
    @CoachOnly
    public void linkSubmoduleToModule(UUID moduleId, UUID submoduleId) {
        log.info("linkSubmoduleToModule called for moduleId {} and submoduleId {}", moduleId, submoduleId);

        LearningModule module = moduleService.getModule(moduleId);
        Submodule submodule = getSubmodule(submoduleId);

        if (moduleSubmoduleRepository.existsById(new ModuleSubmoduleId(moduleId, submoduleId))) {
            log.info("Submodule {} is already linked to module {}", submoduleId, moduleId);
            return;
        }

        int position = moduleSubmoduleRepository.findNextPositionForModule(moduleId);
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, position));
        log.info("Submodule {} linked to module {} at position {}", submoduleId, moduleId, position);
    }

    @Transactional
    @CoachOnly
    public void unlinkSubmoduleFromModule(UUID moduleId, UUID submoduleId) {
        log.info("unlinkSubmoduleFromModule called for moduleId {} and submoduleId {}", moduleId, submoduleId);

        moduleService.getModule(moduleId);
        getSubmodule(submoduleId);

        moduleSubmoduleRepository.deleteById(new ModuleSubmoduleId(moduleId, submoduleId));
    }

    /**
     * One submodule of a course. A submodule that exists but is not part of this course is
     * reported as not found, so a student cannot read submodules of other courses.
     */
    @CoachOrStudent
    public Submodule getSubmoduleForCourse(UUID courseId, UUID submoduleId) {
        log.info("getSubmoduleForCourse called for courseId={} and submoduleId={}", courseId, submoduleId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);

        return submoduleRepository.findByIdAndCourseId(submoduleId, courseId)
                .orElseThrow(() -> NotFoundException.submoduleNotFound(submoduleId));
    }
}
