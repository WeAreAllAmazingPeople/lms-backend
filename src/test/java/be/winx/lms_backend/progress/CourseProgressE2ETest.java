package be.winx.lms_backend.progress;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelab;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.enrollment.domain.Enrollment;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.module.domain.CourseModule;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
import be.winx.lms_backend.progress.domain.CodelabProgress;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CodelabProgressRepository;
import be.winx.lms_backend.submodule.domain.ModuleSubmodule;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path for PRO-2 to PRO-4: a student gets their progress on a course of their class, with the
 * counts per course, module and submodule and the status of every codelab, in the order of the course.
 */
class CourseProgressE2ETest extends E2ETestBase {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Autowired
    private CodelabRepository codelabRepository;

    @Autowired
    private SubmoduleCodelabRepository submoduleCodelabRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private CodelabProgressRepository codelabProgressRepository;

    @Test
    void student_canGetTheirProgressOnCourse() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule submodule = submoduleRepository.save(new Submodule("Object-Oriented Programming"));
        courseModuleRepository.save(new CourseModule(course, module, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 0));

        Codelab done = codelabRepository.save(new Codelab("Create a class", "Learn how to create a class.", null));
        Codelab notStarted = codelabRepository.save(new Codelab("Inheritance", "Learn how to extend a class.", null));
        // Saved out of order: the progress must follow the position, not the insertion order.
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, notStarted, 1));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, done, 0));

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        codelabProgressRepository.save(new CodelabProgress(student, done, ProgressStatus.DONE));

        mockMvc.perform(get("/api/courses/{courseId}/progress/me", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.done").value(1),
                        jsonPath("$.total").value(2),
                        jsonPath("$.modules[0].moduleId").value(module.getId().toString()),
                        jsonPath("$.modules[0].done").value(1),
                        jsonPath("$.modules[0].total").value(2),
                        jsonPath("$.modules[0].submodules[0].submoduleId").value(submodule.getId().toString()),
                        jsonPath("$.modules[0].submodules[0].done").value(1),
                        jsonPath("$.modules[0].submodules[0].total").value(2),
                        jsonPath("$.modules[0].submodules[0].codelabs[0].codelabId").value(done.getId().toString()),
                        jsonPath("$.modules[0].submodules[0].codelabs[0].status").value("DONE"),
                        jsonPath("$.modules[0].submodules[0].codelabs[1].codelabId").value(notStarted.getId().toString()),
                        jsonPath("$.modules[0].submodules[0].codelabs[1].status").value("NOT_STARTED"));
    }
}
