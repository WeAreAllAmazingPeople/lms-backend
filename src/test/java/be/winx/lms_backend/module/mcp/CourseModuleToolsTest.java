package be.winx.lms_backend.module.mcp;

import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.module.api.ModuleMapper;
import be.winx.lms_backend.module.api.dto.ModuleDto;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.service.ModuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * The module tools only pass the caller's Keycloak id and the arguments on to {@link ModuleService} and map
 * the result. Who may do what is tested on the service; how a refusal reaches the client in McpEndpointE2ETest.
 */
@ExtendWith(MockitoExtension.class)
class CourseModuleToolsTest {

    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID MODULE_ID = UUID.randomUUID();

    @Mock
    private ModuleService moduleService;

    private CourseModuleTools courseModuleTools;

    @BeforeEach
    void setUp() {
        // The real mapper: it has no dependencies, and the test then also checks what the AI assistant gets back.
        courseModuleTools = new CourseModuleTools(moduleService, new ModuleMapper());
    }

    @Test
    void listCourseModules_returnsTheModulesOfTheCourseForTheCaller() {
        when(moduleService.getModulesForCourse(COURSE_ID))
                .thenReturn(List.of(new LearningModule("Java Basics"), new LearningModule("Spring Boot")));

        List<ModuleDto> modules = courseModuleTools.listCourseModules(COURSE_ID);

        assertThat(modules).extracting(ModuleDto::name).containsExactly("Java Basics", "Spring Boot");
    }

    @Test
    void listCourseModules_whenTheServiceRefuses_passesTheExceptionOn() {
        NotFoundException notFound = NotFoundException.courseNotFound(COURSE_ID);
        when(moduleService.getModulesForCourse(COURSE_ID)).thenThrow(notFound);

        assertThatThrownBy(() -> courseModuleTools.listCourseModules(COURSE_ID)).isSameAs(notFound);
    }

    @Test
    void getCourseModule_returnsTheModuleOfTheCourse() {
        when(moduleService.getModuleForCourse(COURSE_ID, MODULE_ID)).thenReturn(new LearningModule("Java Basics"));

        ModuleDto module = courseModuleTools.getCourseModule(COURSE_ID, MODULE_ID);

        assertThat(module.name()).isEqualTo("Java Basics");
    }

    @Test
    void linkModuleToCourse_linksTheModule() {
        courseModuleTools.linkModuleToCourse(COURSE_ID, MODULE_ID);

        verify(moduleService).linkModuleToCourse(COURSE_ID, MODULE_ID);
    }

    @Test
    void linkModuleToCourse_whenTheServiceRefuses_passesTheExceptionOn() {
        NotFoundException notFound = NotFoundException.moduleNotFound(MODULE_ID);
        doThrow(notFound).when(moduleService).linkModuleToCourse(COURSE_ID, MODULE_ID);

        assertThatThrownBy(() -> courseModuleTools.linkModuleToCourse(COURSE_ID, MODULE_ID)).isSameAs(notFound);
    }

    @Test
    void unlinkModuleFromCourse_unlinksTheModule() {
        courseModuleTools.unlinkModuleFromCourse(COURSE_ID, MODULE_ID);

        verify(moduleService).unlinkModuleFromCourse(COURSE_ID, MODULE_ID);
    }

    @Test
    void unlinkModuleFromCourse_whenTheServiceRefuses_passesTheExceptionOn() {
        NotFoundException notFound = NotFoundException.courseNotFound(COURSE_ID);
        doThrow(notFound).when(moduleService).unlinkModuleFromCourse(COURSE_ID, MODULE_ID);

        assertThatThrownBy(() -> courseModuleTools.unlinkModuleFromCourse(COURSE_ID, MODULE_ID)).isSameAs(notFound);
    }
}