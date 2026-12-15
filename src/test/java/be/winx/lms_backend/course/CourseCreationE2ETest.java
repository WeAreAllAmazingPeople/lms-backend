package be.winx.lms_backend.course;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path for COU-1: a coach creates a course.
 * Uses a lowercase Keycloak role on purpose, so the real role converter is exercised too.
 */
class CourseCreationE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    /** The course reads look the user up in the database (coach or student?), so the coach must exist there. */
    private String coachToken() {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        return bearerTokenFor(coach.getKeycloakId(), "coach");
    }

    @Test
    void coach_canCreateCourse() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, coachToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Java Fundamentals"}
                                """))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").isNotEmpty(),
                        jsonPath("$.name").value("Java Fundamentals"))
                .andReturn();

        UUID id = UUID.fromString(JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
        Course saved = courseRepository.findById(id).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Java Fundamentals");
    }

    @Test
    void coach_canCreateCourseAndSeeItInTheList() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, coachToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Java Fundamentals"}
                                """))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").isNotEmpty(),
                        jsonPath("$.name").value("Java Fundamentals"))
                .andReturn();

        UUID id = UUID.fromString(JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
        Course saved = courseRepository.findById(id).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Java Fundamentals");

        mockMvc.perform(get("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, coachToken()))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[?(@.id == '%s')].name", id).value("Java Fundamentals"));
    }
}
