package be.winx.lms_backend.course;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.enrollment.domain.Enrollment;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Who sees which course (docs/domain-rules.md §5): the acceptance criteria of the ticket.
 * The student is in two classes of course A (so A must still come back once) and in none of course B.
 */
class CourseVisibilityE2ETest extends E2ETestBase {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    private User coach;
    private User student;
    private Course courseA;
    private Course courseB;

    @BeforeEach
    void setUp() {
        coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        courseA = courseRepository.save(new Course("Java"));
        courseB = courseRepository.save(new Course("Dotnet"));

        enrollmentRepository.save(new Enrollment(student, classGroupLinkedTo("JAVA_2026_09", courseA)));
        enrollmentRepository.save(new Enrollment(student, classGroupLinkedTo("JAVA_2026_11", courseA)));
        classGroupLinkedTo("DOTNET_2026_11", courseB);
    }

    @Test
    void student_seesOnlyTheCoursesOfTheirClasses() throws Exception {
        mockMvc.perform(get("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[*].name").value(contains("Java")));
    }

    @Test
    void student_canOpenACourseOfTheirClass() throws Exception {
        mockMvc.perform(get("/api/courses/{id}", courseA.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.name").value("Java"));
    }

    @Test
    void student_openingAnotherCourse_getsForbidden() throws Exception {
        mockMvc.perform(get("/api/courses/{id}", courseB.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpect(status().isForbidden());
    }

    @Test
    void coach_stillSeesEveryCourse() throws Exception {
        mockMvc.perform(get("/api/courses")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[*].name").value(contains("Dotnet", "Java")));
    }

    private ClassGroup classGroupLinkedTo(String name, Course course) {
        ClassGroup classGroup = new ClassGroup(name, coach);
        classGroup.linkCourse(course);
        return classGroupRepository.save(classGroup);
    }
}