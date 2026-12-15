package be.winx.lms_backend.submodule;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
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
 * Happy paths for reading submodules: the submodules of a module, the submodules of a course (all
 * of them or those of one module), the coach's submodule library, and a single submodule (through
 * its course or by id).
 */
class SubmoduleOverviewE2ETest extends E2ETestBase {

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Test
    void coach_canGetSubmodulesOfModule_inModuleOrder() throws Exception {
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule streams = submoduleRepository.save(new Submodule("Streams"));
        Submodule generics = submoduleRepository.save(new Submodule("Generics"));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, streams, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, generics, 1));

        mockMvc.perform(get("/api/modules/{moduleId}/submodules", module.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(streams.getId().toString()),
                        jsonPath("$[0].name").value("Streams"),
                        jsonPath("$[1].id").value(generics.getId().toString()),
                        jsonPath("$[1].name").value("Generics"));
    }

    @Test
    void student_canGetDistinctSubmodulesOfCourseOfTheirClass() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule fundamentals = moduleRepository.save(new LearningModule("Java Fundamentals"));
        LearningModule advanced = moduleRepository.save(new LearningModule("Advanced Java"));
        courseModuleRepository.save(new CourseModule(course, fundamentals, 0));
        courseModuleRepository.save(new CourseModule(course, advanced, 1));

        Submodule streams = submoduleRepository.save(new Submodule("Streams"));
        Submodule generics = submoduleRepository.save(new Submodule("Generics"));
        moduleSubmoduleRepository.save(new ModuleSubmodule(fundamentals, streams, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(fundamentals, generics, 1));
        moduleSubmoduleRepository.save(new ModuleSubmodule(advanced, streams, 0)); // shared: must appear once

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        mockMvc.perform(get("/api/courses/{courseId}/submodules", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(generics.getId().toString()),
                        jsonPath("$[0].name").value("Generics"),
                        jsonPath("$[1].id").value(streams.getId().toString()),
                        jsonPath("$[1].name").value("Streams"));
    }

    @Test
    void student_canGetSubmodulesOfOneModuleOfCourseOfTheirClass_inModuleOrder() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule fundamentals = moduleRepository.save(new LearningModule("Java Fundamentals"));
        LearningModule advanced = moduleRepository.save(new LearningModule("Advanced Java"));
        courseModuleRepository.save(new CourseModule(course, fundamentals, 0));
        courseModuleRepository.save(new CourseModule(course, advanced, 1));

        Submodule streams = submoduleRepository.save(new Submodule("Streams"));
        Submodule generics = submoduleRepository.save(new Submodule("Generics"));
        Submodule records = submoduleRepository.save(new Submodule("Records"));
        moduleSubmoduleRepository.save(new ModuleSubmodule(fundamentals, streams, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(fundamentals, generics, 1));
        moduleSubmoduleRepository.save(new ModuleSubmodule(advanced, records, 0)); // other module: not listed

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        mockMvc.perform(get("/api/courses/{courseId}/submodules", course.getId())
                        .param("moduleId", fundamentals.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(streams.getId().toString()),
                        jsonPath("$[0].name").value("Streams"),
                        jsonPath("$[1].id").value(generics.getId().toString()),
                        jsonPath("$[1].name").value("Generics"));
    }

    @Test
    void coach_canGetAllSubmodules_includingUnlinkedOnes() throws Exception {
        Submodule unlinked = submoduleRepository.save(new Submodule("Lambdas"));

        mockMvc.perform(get("/api/submodules")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(unlinked.getId().toString()));
    }

    @Test
    void student_canGetOneSubmoduleOfCourseOfTheirClass_butNotOneOfAnotherCourse() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule fundamentals = moduleRepository.save(new LearningModule("Java Fundamentals"));
        courseModuleRepository.save(new CourseModule(course, fundamentals, 0));
        Submodule streams = submoduleRepository.save(new Submodule("Streams"));
        moduleSubmoduleRepository.save(new ModuleSubmodule(fundamentals, streams, 0));

        // A submodule of another course: the student must not be able to read it through their course.
        Course otherCourse = courseRepository.save(new Course("Python 2026"));
        LearningModule python = moduleRepository.save(new LearningModule("Python Basics"));
        courseModuleRepository.save(new CourseModule(otherCourse, python, 0));
        Submodule decorators = submoduleRepository.save(new Submodule("Decorators"));
        moduleSubmoduleRepository.save(new ModuleSubmodule(python, decorators, 0));

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        String token = bearerTokenFor(student.getKeycloakId(), "student");

        mockMvc.perform(get("/api/courses/{courseId}/submodules/{submoduleId}", course.getId(), streams.getId())
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(streams.getId().toString()),
                        jsonPath("$.name").value("Streams"));

        mockMvc.perform(get("/api/courses/{courseId}/submodules/{submoduleId}", course.getId(), decorators.getId())
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound());
    }

    @Test
    void coach_canGetOneSubmoduleById() throws Exception {
        Submodule oop = submoduleRepository.save(new Submodule("Object-Oriented Programming"));

        mockMvc.perform(get("/api/submodules/{id}", oop.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(oop.getId().toString()),
                        jsonPath("$.name").value("Object-Oriented Programming"));
    }
}
