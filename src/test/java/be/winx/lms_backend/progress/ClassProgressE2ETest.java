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
 * Happy path: a coach of a class sees how many codelabs of the class's course each student has done.
 */
class ClassProgressE2ETest extends E2ETestBase {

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
    void coach_canSeeTheProgressOfTheStudentsOfTheirClass() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User ada = userRepository.save(new User(UUID.randomUUID(), "Ada", "ada-" + UUID.randomUUID() + "@test.test", Role.STUDENT));
        User bob = userRepository.save(new User(UUID.randomUUID(), "Bob", "bob-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule submodule = submoduleRepository.save(new Submodule("Object-Oriented Programming"));
        courseModuleRepository.save(new CourseModule(course, module, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 0));
        Codelab classes = codelabRepository.save(new Codelab("Create a class", "Learn how to create a class.", null));
        Codelab inheritance = codelabRepository.save(new Codelab("Inheritance", "Learn how to extend a class.", null));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, classes, 0));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, inheritance, 1));

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(ada, classGroup));
        enrollmentRepository.save(new Enrollment(bob, classGroup));

        codelabProgressRepository.save(new CodelabProgress(ada, classes, ProgressStatus.DONE));
        codelabProgressRepository.save(new CodelabProgress(ada, inheritance, ProgressStatus.DONE));
        codelabProgressRepository.save(new CodelabProgress(bob, classes, ProgressStatus.FEEDBACK_NEEDED));

        mockMvc.perform(get("/api/class-groups/{id}/progress", classGroup.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[?(@.studentId == '%s')].displayName", ada.getId()).value("Ada"),
                        jsonPath("$[?(@.studentId == '%s')].done", ada.getId()).value(2),
                        jsonPath("$[?(@.studentId == '%s')].total", ada.getId()).value(2),
                        jsonPath("$[?(@.studentId == '%s')].done", bob.getId()).value(0),
                        jsonPath("$[?(@.studentId == '%s')].total", bob.getId()).value(2));
    }
}
