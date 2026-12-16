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
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path for PRO-1: a student sets the status of a codelab of a course of their class, then
 * changes it. The first call creates the progress, the second one updates it.
 */
class CodelabProgressE2ETest extends E2ETestBase {

    private static final String PROGRESS_URL = "/api/courses/{courseId}/codelabs/{codelabId}/progress";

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
    void student_canSetAndChangeStatusOfCodelab() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule submodule = submoduleRepository.save(new Submodule("Object-Oriented Programming"));
        courseModuleRepository.save(new CourseModule(course, module, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 0));

        Codelab codelab = codelabRepository.save(
                new Codelab("Create a class", "Learn how to create a class.", "https://example.com/create-a-class"));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, codelab, 0));

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));

        String token = bearerTokenFor(student.getKeycloakId(), "student");

        mockMvc.perform(put(PROGRESS_URL, course.getId(), codelab.getId())
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "DONE"}
                                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.codelabId").value(codelab.getId().toString()),
                        jsonPath("$.status").value("DONE"));

        mockMvc.perform(put(PROGRESS_URL, course.getId(), codelab.getId())
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "BUSY"}
                                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.status").value("BUSY"));

        assertThat(codelabProgressRepository.findByStudentIdAndCodelabId(student.getId(), codelab.getId()))
                .get()
                .extracting(progress -> progress.getStatus())
                .isEqualTo(ProgressStatus.BUSY);
        assertThat(codelabProgressRepository.count()).isEqualTo(1);
    }
}
