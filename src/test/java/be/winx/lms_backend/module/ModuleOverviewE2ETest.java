package be.winx.lms_backend.module;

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
 * Happy paths for reading modules: the modules of a course (COU-3), one module of a course and the
 * coach's module library.
 */
class ModuleOverviewE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Test
    void student_canGetModulesOfCourseOfTheirClass_inCourseOrder() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));
        Course course = courseRepository.save(new Course("Java"));
        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));
        LearningModule spring = moduleRepository.save(new LearningModule("Spring Boot"));
        LearningModule fundamentals = moduleRepository.save(new LearningModule("Java Fundamentals"));
        courseModuleRepository.save(new CourseModule(course, spring, 0));
        courseModuleRepository.save(new CourseModule(course, fundamentals, 1));

        mockMvc.perform(get("/api/courses/{courseId}/modules", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(spring.getId().toString()),
                        jsonPath("$[0].name").value("Spring Boot"),
                        jsonPath("$[1].id").value(fundamentals.getId().toString()),
                        jsonPath("$[1].name").value("Java Fundamentals"));
    }

    @Test
    void student_canGetOneModuleOfCourseOfTheirClass() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));
        Course course = courseRepository.save(new Course("Java"));
        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));
        LearningModule fundamentals = moduleRepository.save(new LearningModule("Java Fundamentals"));
        courseModuleRepository.save(new CourseModule(course, fundamentals, 0));

        mockMvc.perform(get("/api/courses/{courseId}/modules/{moduleId}", course.getId(), fundamentals.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(fundamentals.getId().toString()),
                        jsonPath("$.name").value("Java Fundamentals"));
    }

    @Test
    void coach_canGetAllModules_includingUnlinkedOnes() throws Exception {
        LearningModule unlinked = moduleRepository.save(new LearningModule("Docker"));

        mockMvc.perform(get("/api/modules")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(unlinked.getId().toString()));
    }
}
