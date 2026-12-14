package be.winx.lms_backend.post;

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
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path for the codelab discussion (CDD-2): a student starts a thread on a codelab of their class,
 * a classmate and a coach reply, and the classmate sees the whole thread.
 */
class CodelabDiscussionE2ETest extends E2ETestBase {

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

    @Test
    void classmatesAndCoach_canDiscussACodelabInAThread() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        User author = userRepository.save(new User(UUID.randomUUID(), "Stella", "stella-" + UUID.randomUUID() + "@test.test", Role.STUDENT));
        User classmate = userRepository.save(new User(UUID.randomUUID(), "Musa", "musa-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        Course course = courseRepository.save(new Course("Java 2026"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule submodule = submoduleRepository.save(new Submodule("Streams"));
        courseModuleRepository.save(new CourseModule(course, module, 0));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 0));
        Codelab codelab = codelabRepository.save(new Codelab("Group with streams", "Learn to use groupingBy.", null));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, codelab, 0));

        ClassGroup classGroup = new ClassGroup("CLASS_" + UUID.randomUUID(), coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
        enrollmentRepository.save(new Enrollment(author, classGroup));
        enrollmentRepository.save(new Enrollment(classmate, classGroup));

        MvcResult createdPost = mockMvc.perform(post("/api/class-groups/{classGroupId}/codelabs/{codelabId}/posts",
                        classGroup.getId(), codelab.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(author.getKeycloakId(), "student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "Does anyone understand part 2 of the exercise?", "mood": "CONFUSED"}
                                """))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.author.displayName").value("Stella"),
                        jsonPath("$.mood").value("CONFUSED"),
                        jsonPath("$.replies").isEmpty())
                .andReturn();
        UUID postId = UUID.fromString(JsonPath.read(createdPost.getResponse().getContentAsString(), "$.id"));

        mockMvc.perform(post("/api/posts/{postId}/replies", postId)
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(classmate.getKeycloakId(), "student"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "No, I am stuck there too.", "mood": "STUCK"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/posts/{postId}/replies", postId)
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "Have a look at chapter 3 of the theory."}
                                """))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.author.role").value("COACH"),
                        jsonPath("$.mood").doesNotExist());

        mockMvc.perform(get("/api/class-groups/{classGroupId}/codelabs/{codelabId}/posts", classGroup.getId(), codelab.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(classmate.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(postId.toString()),
                        jsonPath("$[0].content").value("Does anyone understand part 2 of the exercise?"),
                        jsonPath("$[0].author.id").value(author.getId().toString()),
                        jsonPath("$[0].author.email").doesNotExist(),
                        jsonPath("$[0].replies.length()").value(2),
                        jsonPath("$[0].replies[0].author.displayName").value("Musa"),
                        jsonPath("$[0].replies[0].mood").value("STUCK"),
                        jsonPath("$[0].replies[1].author.displayName").value("Coach"));
    }
}
