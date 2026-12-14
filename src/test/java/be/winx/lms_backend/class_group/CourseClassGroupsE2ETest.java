package be.winx.lms_backend.class_group;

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
 * Happy path for the classes of a course (picking the class of a codelab discussion, CDD-2).
 * Two tests on purpose: coaches and students go through a different database query.
 */
class CourseClassGroupsE2ETest extends E2ETestBase {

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
    private Course course;

    /**
     * The course has two classes; the student is in one of them and in a class of another course.
     */
    @BeforeEach
    void setUp() {
        coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        student = userRepository.save(new User(UUID.randomUUID(), "Student", "student-" + UUID.randomUUID() + "@test.test", Role.STUDENT));

        course = courseRepository.save(new Course("Java 2026"));
        Course otherCourse = courseRepository.save(new Course("Dotnet 2026"));

        ClassGroup javaB = classGroupLinkedTo("JAVA_2026_11", course);
        classGroupLinkedTo("JAVA_2026_09", course);
        ClassGroup dotnet = classGroupLinkedTo("DOTNET_2026_11", otherCourse);

        enrollmentRepository.save(new Enrollment(student, javaB));
        enrollmentRepository.save(new Enrollment(student, dotnet));
    }

    @Test
    void coach_getsEveryClassOfTheCourse_sortedByName() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/class-groups", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[*].name").value(contains("JAVA_2026_09", "JAVA_2026_11")));
    }

    @Test
    void student_getsOnlyTheirOwnClassesOfTheCourse() throws Exception {
        mockMvc.perform(get("/api/courses/{courseId}/class-groups", course.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[*].name").value(contains("JAVA_2026_11")));
    }

    private ClassGroup classGroupLinkedTo(String name, Course course) {
        ClassGroup classGroup = new ClassGroup(name, coach);
        classGroup.linkCourse(course);
        return classGroupRepository.save(classGroup);
    }
}
