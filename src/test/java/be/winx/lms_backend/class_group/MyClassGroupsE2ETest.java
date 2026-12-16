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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MyClassGroupsE2ETest extends E2ETestBase {

    @Autowired
    private ClassGroupRepository classGroupRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Test
    void student_seesOnlyTheClassGroupsTheyAreEnrolledIn() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "testCoach", "coach@test.test", Role.COACH));
        User student = userRepository.save(new User(UUID.randomUUID(), "testStudent", "student@test.test", Role.STUDENT));
        Course course = courseRepository.save(new Course("Java 2026"));
        ClassGroup enrolledClass = new ClassGroup("JAVA_2026_09", coach);
        enrolledClass.linkCourse(course);
        classGroupRepository.save(enrolledClass);
        classGroupRepository.save(new ClassGroup("DOTNET_2026_09", coach));
        enrollmentRepository.save(new Enrollment(student, enrolledClass));

        mockMvc.perform(get("/api/class-groups/mine")
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(student.getKeycloakId(), "student"))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$", hasSize(1)),
                        jsonPath("$[0].id").value(enrolledClass.getId().toString()),
                        jsonPath("$[0].name").value("JAVA_2026_09"),
                        jsonPath("$[0].courseId").value(course.getId().toString())
                );
    }
}