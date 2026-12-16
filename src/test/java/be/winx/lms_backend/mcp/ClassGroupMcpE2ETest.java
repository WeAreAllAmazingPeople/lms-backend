package be.winx.lms_backend.mcp;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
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
 * The happy path for the class and enrollment tools, all through POST /mcp. A coach creates a class and lets it
 * follow a course; a student finds the class, enrolls in it and sees its members.
 */
class ClassGroupMcpE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private UserRepository userRepository;

    private McpTestClient mcp;

    @BeforeEach
    void setUp() {
        mcp = new McpTestClient(mockMvc);
    }

    @Test
    void coachCreatesClass_studentEnrollsAndSeesItsMembers() throws Exception {
        Course course = courseRepository.save(new Course("Java Fundamentals"));
        UUID coachKeycloakId = UUID.randomUUID();
        UUID studentKeycloakId = UUID.randomUUID();
        String coachToken = bearerTokenFor(coachKeycloakId, "coach");
        String studentToken = bearerTokenFor(studentKeycloakId, "student");

        // The coach creates the class and lets it follow the course
        mcp.callTool(coachToken, "create_class_group", """
                {"name": "JAVA_2026_09"}""")
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(classGroupRepository.findAll()).extracting(ClassGroup::getName).containsExactly("JAVA_2026_09");
        UUID classGroupId = classGroupRepository.findAll().getFirst().getId();

        mcp.callTool(coachToken, "link_course_to_class_group", """
                {"classGroupId": "%s", "courseId": "%s"}""".formatted(classGroupId, course.getId()))
                .andExpect(jsonPath("$.result.isError").value(false));

        mcp.callTool(coachToken, "list_course_class_groups", """
                {"courseId": "%s"}""".formatted(course.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("JAVA_2026_09")));

        // The student finds the class, enrolls and sees its members
        mcp.callTool(studentToken, "list_class_groups", "{}")
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString(classGroupId.toString())));

        mcp.callTool(studentToken, "enroll_in_class_group", """
                {"classGroupId": "%s"}""".formatted(classGroupId))
                .andExpect(jsonPath("$.result.isError").value(false));

        UUID studentId = userRepository.findByKeycloakId(studentKeycloakId).orElseThrow().getId();
        assertThat(enrollmentRepository.existsByStudentIdAndClassGroupId(studentId, classGroupId)).isTrue();

        mcp.callTool(studentToken, "list_my_class_groups", "{}")
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString(course.getId().toString())));

        mcp.callTool(studentToken, "get_class_group", """
                {"classGroupId": "%s"}""".formatted(classGroupId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(allOf(
                                containsString("coach " + coachKeycloakId),
                                containsString("student " + studentKeycloakId))));
    }
}
