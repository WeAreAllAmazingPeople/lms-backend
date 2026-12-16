package be.winx.lms_backend.submodule.mcp;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.security.CurrentUser;
import be.winx.lms_backend.submodule.api.SubmoduleMapper;
import be.winx.lms_backend.submodule.api.dto.SubmoduleDto;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseSubmoduleToolsTest {

    private static final UUID KEYCLOAK_ID = UUID.randomUUID();
    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID MODULE_ID = UUID.randomUUID();

    @Mock
    private SubmoduleService submoduleService;

    @Mock
    private CurrentUser currentUser;

    private CourseSubmoduleTools courseSubmoduleTools;

    @BeforeEach
    void setUp() {
        courseSubmoduleTools = new CourseSubmoduleTools(submoduleService, new SubmoduleMapper(), currentUser);
        when(currentUser.keycloakId()).thenReturn(KEYCLOAK_ID);
    }

    @Test
    void listCourseSubmodules_withoutModule_returnsAllSubmodulesOfTheCourse() {
        when(submoduleService.getSubmodulesForCourse(KEYCLOAK_ID, COURSE_ID))
                .thenReturn(List.of(new Submodule("Generics"), new Submodule("Streams")));

        List<SubmoduleDto> submodules = courseSubmoduleTools.listCourseSubmodules(COURSE_ID, null);

        assertThat(submodules).extracting(SubmoduleDto::name).containsExactly("Generics", "Streams");
    }

    @Test
    void listCourseSubmodules_withModule_returnsOnlyThatModulesSubmodules() {
        when(submoduleService.getSubmodulesForCourseModule(KEYCLOAK_ID, COURSE_ID, MODULE_ID))
                .thenReturn(List.of(new Submodule("Streams")));

        List<SubmoduleDto> submodules = courseSubmoduleTools.listCourseSubmodules(COURSE_ID, MODULE_ID);

        assertThat(submodules).extracting(SubmoduleDto::name).containsExactly("Streams");
    }

    @Test
    void listCourseSubmodules_whenTheServiceRefuses_passesTheExceptionOn() {
        ForbiddenException forbidden = new ForbiddenException("You are not enrolled in this course");
        when(submoduleService.getSubmodulesForCourse(KEYCLOAK_ID, COURSE_ID)).thenThrow(forbidden);

        assertThatThrownBy(() -> courseSubmoduleTools.listCourseSubmodules(COURSE_ID, null)).isSameAs(forbidden);
    }
}