package be.winx.lms_backend.class_group.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassGroupServiceTest {

    @Mock
    private ClassGroupRepository classGroupRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserService userService;

    @Mock
    private CourseService courseService;

    @Mock
    private CodelabRepository codelabRepository;

    @InjectMocks
    private ClassGroupService classGroupService;

    @Test
    void createClassGroup_whenDuplicateName_throwsForbiddenException() {
        UUID coachKeycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(coachKeycloakId))
                .thenReturn(new User(coachKeycloakId, "Test Coach", "coach@test.test", Role.COACH));
        String duplicateName = "JAVAFIN_2026_09";
        when(classGroupRepository.existsByName(eq(duplicateName)))
                .thenReturn(true);

        assertThatThrownBy(() -> classGroupService.createClassGroup(coachKeycloakId, new CreateClassGroupRequest(duplicateName)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A class-group with name " + duplicateName + " already exists.");
    }

    @Test
    void createClassGroup_whenUserIsNotACoach_throwsForbiddenException() {
        UUID studentKeycloakId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(studentKeycloakId))
                .thenReturn(new User(studentKeycloakId, "Test Student", "student@test.test", Role.STUDENT));

        assertThatThrownBy(() -> classGroupService.createClassGroup(studentKeycloakId, new CreateClassGroupRequest("JAVAFIN_2026_09")))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId=" + studentKeycloakId + " is not allowed to create a class group.");
    }

    @Test
    void getClassGroupOverview_asCoachOfClass_returnsMembers() {
        User coach = savedUser(Role.COACH);
        User student = savedUser(Role.STUDENT);
        ClassGroup classGroup = savedClassGroup(coach);
        when(userService.getUserByKeycloakId(coach.getKeycloakId())).thenReturn(coach);
        when(classGroupRepository.findById(classGroup.getId())).thenReturn(Optional.of(classGroup));
        when(enrollmentRepository.findStudentsByClassGroupId(classGroup.getId())).thenReturn(List.of(student));

        ClassGroupOverview overview = classGroupService.getClassGroupOverview(coach.getKeycloakId(), classGroup.getId());

        assertThat(overview.coaches()).containsExactly(coach);
        assertThat(overview.students()).containsExactly(student);
    }

    @Test
    void getClassGroupOverview_asEnrolledStudent_returnsMembers() {
        User coach = savedUser(Role.COACH);
        User student = savedUser(Role.STUDENT);
        ClassGroup classGroup = savedClassGroup(coach);
        when(userService.getUserByKeycloakId(student.getKeycloakId())).thenReturn(student);
        when(classGroupRepository.findById(classGroup.getId())).thenReturn(Optional.of(classGroup));
        when(enrollmentRepository.existsByStudentIdAndClassGroupId(student.getId(), classGroup.getId())).thenReturn(true);
        when(enrollmentRepository.findStudentsByClassGroupId(classGroup.getId())).thenReturn(List.of(student));

        ClassGroupOverview overview = classGroupService.getClassGroupOverview(student.getKeycloakId(), classGroup.getId());

        assertThat(overview.coaches()).containsExactly(coach);
        assertThat(overview.students()).containsExactly(student);
    }

    @Test
    void getClassGroupOverview_whenNotAMember_throwsForbiddenException() {
        User coachOfClass = savedUser(Role.COACH);
        User otherCoach = savedUser(Role.COACH);
        ClassGroup classGroup = savedClassGroup(coachOfClass);
        when(userService.getUserByKeycloakId(otherCoach.getKeycloakId())).thenReturn(otherCoach);
        when(classGroupRepository.findById(classGroup.getId())).thenReturn(Optional.of(classGroup));
        when(enrollmentRepository.existsByStudentIdAndClassGroupId(otherCoach.getId(), classGroup.getId())).thenReturn(false);

        assertThatThrownBy(() -> classGroupService.getClassGroupOverview(otherCoach.getKeycloakId(), classGroup.getId()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId=" + otherCoach.getKeycloakId() + " is not a member of classGroup with id=" + classGroup.getId() + ".");
    }

    @Test
    void getClassGroupsForCourse_asCoach_returnsEveryClassOfTheCourse() {
        User coach = savedUser(Role.COACH);
        UUID courseId = UUID.randomUUID();
        List<ClassGroup> classGroups = List.of(savedClassGroup(coach));
        when(userService.getUserByKeycloakId(coach.getKeycloakId())).thenReturn(coach);
        when(classGroupRepository.findAllByCourseIdOrderByName(courseId)).thenReturn(classGroups);

        assertThat(classGroupService.getClassGroupsForCourse(coach.getKeycloakId(), courseId))
                .isEqualTo(classGroups);
    }

    @Test
    void getClassGroupsForCourse_asStudent_returnsOnlyTheirOwnClassesOfTheCourse() {
        User coach = savedUser(Role.COACH);
        User student = savedUser(Role.STUDENT);
        UUID courseId = UUID.randomUUID();
        List<ClassGroup> ownClassGroups = List.of(savedClassGroup(coach));
        when(userService.getUserByKeycloakId(student.getKeycloakId())).thenReturn(student);
        when(classGroupRepository.findAllByStudentIdAndCourseIdOrderByName(student.getId(), courseId))
                .thenReturn(ownClassGroups);

        assertThat(classGroupService.getClassGroupsForCourse(student.getKeycloakId(), courseId))
                .isEqualTo(ownClassGroups);
    }

    @Test
    void getClassGroupsForCourse_asAdmin_throwsForbiddenException() {
        User admin = savedUser(Role.ADMIN);
        UUID courseId = UUID.randomUUID();
        when(userService.getUserByKeycloakId(admin.getKeycloakId())).thenReturn(admin);

        assertThatThrownBy(() -> classGroupService.getClassGroupsForCourse(admin.getKeycloakId(), courseId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User with keycloakId=" + admin.getKeycloakId()
                        + " is not allowed to view the classes of course with id=" + courseId + ".");
    }

    @Test
    void getClassGroupsForCourse_whenCourseDoesNotExist_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenThrow(NotFoundException.courseNotFound(courseId));

        assertThatThrownBy(() -> classGroupService.getClassGroupsForCourse(UUID.randomUUID(), courseId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Course with Id " + courseId + " not found.");
        verifyNoInteractions(classGroupRepository);
    }

    @Test
    void getClassGroupsForCodelab_returnsEveryClassThatFollowsTheCodelab() {
        UUID codelabId = UUID.randomUUID();
        List<ClassGroup> classGroups = List.of(savedClassGroup(savedUser(Role.COACH)));
        when(codelabRepository.existsById(codelabId)).thenReturn(true);
        when(classGroupRepository.findAllFollowingCodelabOrderByName(codelabId)).thenReturn(classGroups);

        assertThat(classGroupService.getClassGroupsForCodelab(codelabId)).isEqualTo(classGroups);
    }

    @Test
    void getClassGroupsForCodelab_whenCodelabDoesNotExist_throwsNotFoundException() {
        UUID codelabId = UUID.randomUUID();
        when(codelabRepository.existsById(codelabId)).thenReturn(false);

        assertThatThrownBy(() -> classGroupService.getClassGroupsForCodelab(codelabId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Codelab with Id " + codelabId + " not found.");
        verifyNoInteractions(classGroupRepository);
    }

    private static User savedUser(Role role) {
        User user = new User(UUID.randomUUID(), "Test " + role, UUID.randomUUID() + "@test.test", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private static ClassGroup savedClassGroup(User coach) {
        ClassGroup classGroup = new ClassGroup("JAVAFIN_2026_09", coach);
        ReflectionTestUtils.setField(classGroup, "id", UUID.randomUUID());
        return classGroup;
    }
}