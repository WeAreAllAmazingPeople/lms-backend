package be.winx.lms_backend.codelab;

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
 * Happy paths for listing codelabs: the codelabs of a submodule (directly and through a course),
 * the codelabs of a course and the coach's codelab library.
 */
class CodelabOverviewE2ETest extends E2ETestBase {

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private CodelabRepository codelabRepository;

    @Autowired
    private SubmoduleCodelabRepository submoduleCodelabRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Test
    void coach_canGetCodelabsOfSubmodule_inSubmoduleOrder() throws Exception {
        Submodule submodule = submoduleRepository.save(new Submodule("Object-Oriented Programming"));
        Codelab writeTest = codelabRepository.save(new Codelab("Write a test", "Test your class.", null));
        Codelab createClass = codelabRepository.save(new Codelab("Create a class", "Learn how to create a class.", null));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, writeTest, 0));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, createClass, 1));

        mockMvc.perform(get("/api/submodules/{submoduleId}/codelabs", submodule.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(writeTest.getId().toString()),
                        jsonPath("$[0].name").value("Write a test"),
                        jsonPath("$[1].id").value(createClass.getId().toString()),
                        jsonPath("$[1].name").value("Create a class"));
    }

    @Test
    void student_canGetDistinctCodelabsOfCourseOfTheirClass() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule oop = submoduleRepository.save(new Submodule("Object-Oriented Programming"));
        Submodule testing = submoduleRepository.save(new Submodule("Testing"));
        courseModuleRepository.save(new CourseModule(course, module, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, oop, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, testing, 1));

        Codelab createClass = codelabRepository.save(new Codelab("Create a class", "Learn how to create a class.", null));
        Codelab writeTest = codelabRepository.save(new Codelab("Write a test", "Test your class.", null));
        submoduleCodelabRepository.save(new SubmoduleCodelab(oop, createClass, 0));
        submoduleCodelabRepository.save(new SubmoduleCodelab(oop, writeTest, 1));
        submoduleCodelabRepository.save(new SubmoduleCodelab(testing, writeTest, 0)); // shared: must appear once

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        mockMvc.perform(get("/api/courses/{courseId}/codelabs", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(createClass.getId().toString()),
                        jsonPath("$[1].id").value(writeTest.getId().toString()));
    }

    @Test
    void student_canGetCodelabsOfSubmoduleOfCourseOfTheirClass_inSubmoduleOrder() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule oop = submoduleRepository.save(new Submodule("Object-Oriented Programming"));
        Submodule testing = submoduleRepository.save(new Submodule("Testing"));
        courseModuleRepository.save(new CourseModule(course, module, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, oop, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, testing, 1));

        Codelab writeTest = codelabRepository.save(new Codelab("Write a test", "Test your class.", null));
        Codelab createClass = codelabRepository.save(new Codelab("Create a class", "Learn how to create a class.", null));
        Codelab mockDependency = codelabRepository.save(new Codelab("Mock a dependency", "Use Mockito.", null));
        submoduleCodelabRepository.save(new SubmoduleCodelab(oop, writeTest, 0));
        submoduleCodelabRepository.save(new SubmoduleCodelab(oop, createClass, 1));
        submoduleCodelabRepository.save(new SubmoduleCodelab(testing, mockDependency, 0)); // other submodule: not listed

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        mockMvc.perform(get("/api/courses/{courseId}/codelabs", course.getId())
                        .param("submoduleId", oop.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(writeTest.getId().toString()),
                        jsonPath("$[0].name").value("Write a test"),
                        jsonPath("$[1].id").value(createClass.getId().toString()));
    }

    @Test
    void coach_canGetAllCodelabs_includingUnlinkedOnes() throws Exception {
        Codelab unlinked = codelabRepository.save(new Codelab("Use an interface", "Learn how to use an interface.", null));

        mockMvc.perform(get("/api/codelabs")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(unlinked.getId().toString()));
    }
}
