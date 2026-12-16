package be.winx.lms_backend.mcp;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * AI-1: "mark the codelab 'Streams kata' as Done" through POST /mcp. A student sets the status of a codelab of
 * the course of their class, and their progress on the course then counts it as done.
 */
class ProgressMcpE2ETest extends E2ETestBase {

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

    private McpTestClient mcp;

    @BeforeEach
    void setUp() {
        mcp = new McpTestClient(mockMvc);
    }

    @Test
    void student_canMarkCodelabAsDoneAndSeeTheirProgress() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT));
        Course course = courseRepository.save(new Course("Java Fundamentals"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Basics"));
        Submodule submodule = submoduleRepository.save(new Submodule("Streams"));
        Codelab codelab = codelabRepository.save(new Codelab("Streams kata", "Filter and map a list", null));
        courseModuleRepository.save(new CourseModule(course, module, 1));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 1));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, codelab, 1));
        ClassGroup classGroup = new ClassGroup("JAVA_2026_09", coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(student, classGroup));
        String token = bearerTokenFor(student.getKeycloakId(), "student");

        mcp.callTool(token, "update_codelab_progress", """
                {"courseId": "%s", "codelabId": "%s", "status": "DONE"}""".formatted(course.getId(), codelab.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("DONE")));

        assertThat(codelabProgressRepository.findByStudentIdAndCodelabId(student.getId(), codelab.getId()))
                .get()
                .extracting(CodelabProgress::getStatus)
                .isEqualTo(ProgressStatus.DONE);

        mcp.callTool(token, "get_my_course_progress", """
                {"courseId": "%s"}""".formatted(course.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(allOf(
                                containsString("\"done\":1"),
                                containsString("\"total\":1"))));
    }
}
