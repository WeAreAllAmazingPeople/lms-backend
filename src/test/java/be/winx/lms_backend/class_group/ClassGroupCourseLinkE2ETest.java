package be.winx.lms_backend.class_group;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Linking a course to a class, at creation or later. We check the link through
 * GET /api/courses/{courseId}/class-groups, the way the rest of the app reads it.
 */
class ClassGroupCourseLinkE2ETest extends E2ETestBase {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    private User coach;
    private Course course;

    @BeforeEach
    void setUp() {
        coach = savedCoach();
        course = courseRepository.save(new Course("Java 2026"));
    }

    @Test
    void coach_createsClassGroupWithACourse_classIsLinkedToThatCourse() throws Exception {
        mockMvc.perform(post("/api/class-groups")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "JAVA_2026_11", "courseId": "%s" }
                                """.formatted(course.getId())))
                .andExpect(status().isCreated());

        expectClassesOfCourse("JAVA_2026_11");
    }

    @Test
    void coach_createsClassGroupWithAnUnknownCourse_getsNotFound() throws Exception {
        mockMvc.perform(post("/api/class-groups")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "JAVA_2026_11", "courseId": "%s" }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isNotFound());
    }

    @Test
    void coachOfClass_linksACourseToAnExistingClass() throws Exception {
        ClassGroup classGroup = classGroupRepository.save(new ClassGroup("JAVA_2026_11", coach));

        linkCourse(coach, classGroup.getId(), course.getId())
                .andExpect(status().isNoContent());

        expectClassesOfCourse("JAVA_2026_11");
    }

    @Test
    void coachOfAnotherClass_cannotLinkACourse() throws Exception {
        ClassGroup classGroup = classGroupRepository.save(new ClassGroup("JAVA_2026_11", coach));
        User otherCoach = savedCoach();

        linkCourse(otherCoach, classGroup.getId(), course.getId())
                .andExpect(status().isForbidden());
    }

    @Test
    void linkingWithoutACourse_isABadRequest() throws Exception {
        ClassGroup classGroup = classGroupRepository.save(new ClassGroup("JAVA_2026_11", coach));

        mockMvc.perform(put("/api/class-groups/{id}/course", classGroup.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions linkCourse(User user, UUID classGroupId, UUID courseId) throws Exception {
        return mockMvc.perform(put("/api/class-groups/{id}/course", classGroupId)
                .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(user.getKeycloakId(), "coach"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "courseId": "%s" }
                        """.formatted(courseId)));
    }

    private void expectClassesOfCourse(String... names) throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/class-groups", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[*].name").value(contains(names)));
    }

    private User savedCoach() {
        return userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
    }
}