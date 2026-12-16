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
import be.winx.lms_backend.post.domain.CodelabPost;
import be.winx.lms_backend.post.domain.CodelabPostReply;
import be.winx.lms_backend.post.repository.CodelabPostReplyRepository;
import be.winx.lms_backend.post.repository.CodelabPostRepository;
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
 * The happy path for the discussion tools, all through POST /mcp. A student asks a question about a codelab in
 * their class, a coach answers it, and the student reads the thread.
 */
class DiscussionMcpE2ETest extends E2ETestBase {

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
    private CodelabPostRepository codelabPostRepository;

    @Autowired
    private CodelabPostReplyRepository codelabPostReplyRepository;

    private McpTestClient mcp;

    @BeforeEach
    void setUp() {
        mcp = new McpTestClient(mockMvc);
    }

    @Test
    void studentPostsCoachRepliesAndStudentReadsTheDiscussion() throws Exception {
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
        String studentToken = bearerTokenFor(student.getKeycloakId(), "student");
        String coachToken = bearerTokenFor(coach.getKeycloakId(), "coach");

        mcp.callTool(studentToken, "create_codelab_post", """
                {"classGroupId": "%s", "codelabId": "%s", "content": "How do I start?", "mood": "CONFUSED"}"""
                .formatted(classGroup.getId(), codelab.getId()))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(codelabPostRepository.findAll()).extracting(CodelabPost::getContent)
                .containsExactly("How do I start?");
        UUID postId = codelabPostRepository.findAll().getFirst().getId();

        mcp.callTool(coachToken, "reply_to_post", """
                {"postId": "%s", "content": "Start with filter."}""".formatted(postId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(codelabPostReplyRepository.findAll()).extracting(CodelabPostReply::getContent)
                .containsExactly("Start with filter.");

        mcp.callTool(studentToken, "get_codelab_discussion", """
                {"classGroupId": "%s", "codelabId": "%s"}""".formatted(classGroup.getId(), codelab.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(allOf(
                                containsString("How do I start?"),
                                containsString("CONFUSED"),
                                containsString("Start with filter."))));
    }
}
