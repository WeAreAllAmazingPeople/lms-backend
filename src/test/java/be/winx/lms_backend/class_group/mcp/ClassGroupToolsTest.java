package be.winx.lms_backend.class_group.mcp;

import be.winx.lms_backend.class_group.api.ClassGroupMapper;
import be.winx.lms_backend.class_group.api.dto.ClassGroupDto;
import be.winx.lms_backend.class_group.api.dto.ClassGroupOverviewDto;
import be.winx.lms_backend.class_group.api.dto.ClassMemberDto;
import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.service.ClassGroupOverview;
import be.winx.lms_backend.class_group.service.ClassGroupService;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The class tools only pass the arguments on to {@link ClassGroupService} and map the result.
 * Who may do what and which arguments are valid is tested in ClassGroupServiceGuardsTest; how a refusal reaches
 * the client in McpEndpointE2ETest.
 */
@ExtendWith(MockitoExtension.class)
class ClassGroupToolsTest {

    private static final UUID CLASS_GROUP_ID = UUID.randomUUID();
    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID CODELAB_ID = UUID.randomUUID();

    private final User coach = new User(UUID.randomUUID(), "Coach", "coach@test.test", Role.COACH);

    @Mock
    private ClassGroupService classGroupService;

    private ClassGroupTools classGroupTools;

    @BeforeEach
    void setUp() {
        classGroupTools = new ClassGroupTools(classGroupService, new ClassGroupMapper());
    }

    @Test
    void createClassGroup_passesNameAndCourseAsTheRequest() {
        when(classGroupService.createClassGroup(new CreateClassGroupRequest("JAVA_2026_09", COURSE_ID)))
                .thenReturn(new ClassGroup("JAVA_2026_09", coach));

        ClassGroupDto classGroup = classGroupTools.createClassGroup("JAVA_2026_09", COURSE_ID);

        assertThat(classGroup.name()).isEqualTo("JAVA_2026_09");
    }

    @Test
    void createClassGroup_withoutCourse_passesNoCourse() {
        when(classGroupService.createClassGroup(new CreateClassGroupRequest("JAVA_2026_09", null)))
                .thenReturn(new ClassGroup("JAVA_2026_09", coach));

        ClassGroupDto classGroup = classGroupTools.createClassGroup("JAVA_2026_09", null);

        assertThat(classGroup.courseId()).isNull();
    }

    @Test
    void listClassGroups_returnsEveryClass() {
        when(classGroupService.getAllClassGroups()).thenReturn(List.of(
                new ClassGroup("JAVA_2026_09", coach), new ClassGroup("SPRING_2026_10", coach)));

        List<ClassGroupDto> classGroups = classGroupTools.listClassGroups();

        assertThat(classGroups).extracting(ClassGroupDto::name).containsExactly("JAVA_2026_09", "SPRING_2026_10");
    }

    @Test
    void listMyClassGroups_returnsTheCallersClasses() {
        when(classGroupService.getMyClassGroups()).thenReturn(List.of(new ClassGroup("JAVA_2026_09", coach)));

        List<ClassGroupDto> classGroups = classGroupTools.listMyClassGroups();

        assertThat(classGroups).extracting(ClassGroupDto::name).containsExactly("JAVA_2026_09");
    }

    @Test
    void getClassGroup_returnsTheClassWithItsMembers() {
        User student = new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT);
        when(classGroupService.getClassGroupOverview(CLASS_GROUP_ID)).thenReturn(
                new ClassGroupOverview(CLASS_GROUP_ID, "JAVA_2026_09", List.of(coach), List.of(student)));

        ClassGroupOverviewDto overview = classGroupTools.getClassGroup(CLASS_GROUP_ID);

        assertThat(overview.id()).isEqualTo(CLASS_GROUP_ID);
        assertThat(overview.coaches()).extracting(ClassMemberDto::displayName).containsExactly("Coach");
        assertThat(overview.students()).extracting(ClassMemberDto::displayName).containsExactly("Student");
    }

    @Test
    void linkCourseToClassGroup_linksTheCourse() {
        classGroupTools.linkCourseToClassGroup(CLASS_GROUP_ID, COURSE_ID);

        verify(classGroupService).linkCourse(CLASS_GROUP_ID, COURSE_ID);
    }

    @Test
    void listCourseClassGroups_returnsTheClassesOfTheCourse() {
        when(classGroupService.getClassGroupsForCourse(COURSE_ID))
                .thenReturn(List.of(new ClassGroup("JAVA_2026_09", coach)));

        List<ClassGroupDto> classGroups = classGroupTools.listCourseClassGroups(COURSE_ID);

        assertThat(classGroups).extracting(ClassGroupDto::name).containsExactly("JAVA_2026_09");
    }

    @Test
    void listCodelabClassGroups_returnsTheClassesThatFollowTheCodelab() {
        when(classGroupService.getClassGroupsForCodelab(CODELAB_ID))
                .thenReturn(List.of(new ClassGroup("JAVA_2026_09", coach)));

        List<ClassGroupDto> classGroups = classGroupTools.listCodelabClassGroups(CODELAB_ID);

        assertThat(classGroups).extracting(ClassGroupDto::name).containsExactly("JAVA_2026_09");
    }
}
