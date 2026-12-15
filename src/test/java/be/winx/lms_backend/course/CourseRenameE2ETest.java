package be.winx.lms_backend.course;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path for COU-2: a coach changes the name of a course,
 * and the new name is what you get when you load the course again.
 */
class CourseRenameE2ETest extends E2ETestBase {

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
    void coach_canRenameCourse() throws Exception {
        UUID id = courseRepository.save(new Course("Java Fundamentals")).getId();
        String coach = coachToken();

        mockMvc.perform(put("/api/courses/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, coach)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Java Advanced"}
                                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(id.toString()),
                        jsonPath("$.name").value("Java Advanced"));

        mockMvc.perform(get("/api/courses/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, coach))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.name").value("Java Advanced"));
    }
}