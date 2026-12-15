package be.winx.lms_backend.course.service;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseAccessServiceTest {

    @Mock
    private CourseService courseService;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private EnrollmentService enrollmentService;

    @Mock
    private UserService userService;

    @InjectMocks
    private CourseAccessService courseAccessService;

    private final Course java = new Course("Java");
    private final Course dotnet = new Course("Dotnet");

    @Test
    void getVisibleCourses_asCoach_returnsEveryCourse() {
        User coach = savedUser(Role.COACH);
        when(userService.getUserByKeycloakId(coach.getKeycloakId())).thenReturn(coach);
        when(courseService.getCourses()).thenReturn(List.of(dotnet, java));

        assertThat(courseAccessService.getVisibleCourses(coach.getKeycloakId())).containsExactly(dotnet, java);
        verifyNoInteractions(courseRepository);
    }

    @Test
    void getVisibleCourses_asStudent_returnsOnlyTheCoursesOfTheirClasses() {
        User student = savedUser(Role.STUDENT);
        when(userService.getUserByKeycloakId(student.getKeycloakId())).thenReturn(student);
        when(courseRepository.findAllForStudentOrderByName(student.getId())).thenReturn(List.of(java));

        assertThat(courseAccessService.getVisibleCourses(student.getKeycloakId())).containsExactly(java);
    }

    @Test
    void getVisibleCourses_asAdmin_throwsForbiddenException() {
        User admin = savedUser(Role.ADMIN);
        when(userService.getUserByKeycloakId(admin.getKeycloakId())).thenReturn(admin);

        assertThatThrownBy(() -> courseAccessService.getVisibleCourses(admin.getKeycloakId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getVisibleCourse_whenTheUserMayViewIt_returnsTheCourse() {
        UUID keycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenReturn(java);

        assertThat(courseAccessService.getVisibleCourse(keycloakId, courseId)).isSameAs(java);
    }

    @Test
    void getVisibleCourse_whenTheStudentIsNotInAClassOfTheCourse_throwsForbiddenException() {
        UUID keycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenReturn(java);
        doThrow(new ForbiddenException("not allowed"))
                .when(enrollmentService).assertCanViewCourse(keycloakId, courseId);

        assertThatThrownBy(() -> courseAccessService.getVisibleCourse(keycloakId, courseId))
                .isInstanceOf(ForbiddenException.class);
    }

    private static User savedUser(Role role) {
        User user = new User(UUID.randomUUID(), "Test " + role, UUID.randomUUID() + "@test.test", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}