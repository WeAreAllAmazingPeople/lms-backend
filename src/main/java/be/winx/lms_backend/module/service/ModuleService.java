package be.winx.lms_backend.module.service;

import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.common.security.CoachOnly;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.module.domain.CourseModule;
import be.winx.lms_backend.module.domain.CourseModuleId;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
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
public class ModuleService {

    private static final Logger log = LoggerFactory.getLogger(ModuleService.class);

    private final ModuleRepository moduleRepository;
    private final CourseModuleRepository courseModuleRepository;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public ModuleService(ModuleRepository moduleRepository,
                         CourseModuleRepository courseModuleRepository,
                         CourseService courseService,
                         EnrollmentService enrollmentService) {
        this.moduleRepository = moduleRepository;
        this.courseModuleRepository = courseModuleRepository;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    /**
     * Creates a module. When a course is given, the module is linked to it right away;
     * otherwise it exists on its own until a coach links it.
     */
    @Transactional
    @CoachOnly
    public LearningModule createModule(@NotBlank @Size(max = 255) String name, @Nullable UUID courseId) {
        log.info("createModule called for courseId {}", courseId);

        LearningModule created = moduleRepository.save(new LearningModule(name));
        if (courseId != null) {
            linkModuleToCourse(courseId, created.getId());
        }

        log.info("New module {} created", created.getId());
        return created;
    }

    @CoachOnly
    public LearningModule getModule(UUID moduleId) {
        log.info("getModule called for moduleId {}", moduleId);
        return moduleRepository.findById(moduleId)
                .orElseThrow(() -> NotFoundException.moduleNotFound(moduleId));
    }

    /**
     * Changes the name of a module. A module exists once (domain-rules §3),
     * so the new name shows up in every course it is linked to.
     */
    @Transactional
    @CoachOnly
    public LearningModule renameModule(UUID moduleId, @NotBlank @Size(max = 255) String name) {
        log.info("renameModule called for moduleId {}", moduleId);

        LearningModule module = getModule(moduleId);
        module.rename(name);

        log.info("Module {} renamed", moduleId);
        return module;
    }

    @CoachOnly
    public List<LearningModule> getAllModules() {
        log.info("getAllModules called");
        return moduleRepository.findAllByOrderByNameAsc();
    }

    /** The modules of a course, in their order, if the caller may see the course. */
    @CoachOrStudent
    public List<LearningModule> getModulesForCourse(UUID courseId) {
        log.info("getModulesForCourse called for courseId={}", courseId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);

        return moduleRepository.findAllByCourseIdOrderByPosition(courseId);
    }

    /**
     * One module of a course. A module that exists but is not part of this course is reported as
     * not found, so a student cannot read modules of other courses.
     */
    @CoachOrStudent
    public LearningModule getModuleForCourse(UUID courseId, UUID moduleId) {
        log.info("getModuleForCourse called for courseId={} and moduleId={}", courseId, moduleId);

        courseService.getCourse(courseId);
        enrollmentService.assertCanViewCourse(courseId);
        if (!courseModuleRepository.existsById(new CourseModuleId(courseId, moduleId))) {
            throw NotFoundException.moduleNotFound(moduleId);
        }

        // The repository, not getModule(): that is the coach-only library lookup.
        return moduleRepository.findById(moduleId)
                .orElseThrow(() -> NotFoundException.moduleNotFound(moduleId));
    }

    /**
     * Links a module to a course, at the end of the course. Linking a module that is already
     * linked changes nothing (idempotent).
     */
    @Transactional
    @CoachOnly
    public void linkModuleToCourse(UUID courseId, UUID moduleId) {
        log.info("linkModuleToCourse called for courseId {} and moduleId {}", courseId, moduleId);

        Course course = courseService.getCourse(courseId);
        LearningModule module = getModule(moduleId);

        if (courseModuleRepository.existsById(new CourseModuleId(courseId, moduleId))) {
            log.info("Module {} is already linked to course {}", moduleId, courseId);
            return;
        }

        int position = courseModuleRepository.findNextPositionForCourse(courseId);
        courseModuleRepository.save(new CourseModule(course, module, position));
        log.info("Module {} linked to course {} at position {}", moduleId, courseId, position);
    }

    /**
     * Removes the link between a module and a course. The module itself is never deleted.
     * Unlinking a module that is not linked changes nothing (idempotent).
     */
    @Transactional
    @CoachOnly
    public void unlinkModuleFromCourse(UUID courseId, UUID moduleId) {
        log.info("unlinkModuleFromCourse called for courseId {} and moduleId {}", courseId, moduleId);

        courseService.getCourse(courseId);
        getModule(moduleId);

        courseModuleRepository.deleteById(new CourseModuleId(courseId, moduleId));
    }
}
