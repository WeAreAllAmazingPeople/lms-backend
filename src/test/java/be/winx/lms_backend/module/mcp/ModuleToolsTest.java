package be.winx.lms_backend.module.mcp;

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
import static org.mockito.Mockito.when;

/**
 * The module library tools only pass the arguments on to {@link ModuleService} and map the result.
 * Who may do what and which arguments are valid is tested in ModuleServiceGuardsTest; how a refusal reaches
 * the client in McpEndpointE2ETest.
 */
@ExtendWith(MockitoExtension.class)
class ModuleToolsTest {

    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID MODULE_ID = UUID.randomUUID();

    @Mock
    private ModuleService moduleService;

    private ModuleTools moduleTools;

    @BeforeEach
    void setUp() {
        // The real mapper: it has no dependencies, and the test then also checks what the AI assistant gets back.
        moduleTools = new ModuleTools(moduleService, new ModuleMapper());
    }

    @Test
    void listModules_returnsEveryModuleOfTheLibrary() {
        when(moduleService.getAllModules())
                .thenReturn(List.of(new LearningModule("Java Basics"), new LearningModule("Spring Boot")));

        List<ModuleDto> modules = moduleTools.listModules();

        assertThat(modules).extracting(ModuleDto::name).containsExactly("Java Basics", "Spring Boot");
    }

    @Test
    void getModule_returnsTheModule() {
        when(moduleService.getModule(MODULE_ID)).thenReturn(new LearningModule("Java Basics"));

        ModuleDto module = moduleTools.getModule(MODULE_ID);

        assertThat(module.name()).isEqualTo("Java Basics");
    }

    @Test
    void createModule_withCourse_createsTheModuleInThatCourse() {
        when(moduleService.createModule("Java Basics", COURSE_ID)).thenReturn(new LearningModule("Java Basics"));

        ModuleDto module = moduleTools.createModule("Java Basics", COURSE_ID);

        assertThat(module.name()).isEqualTo("Java Basics");
    }

    @Test
    void createModule_withoutCourse_createsAModuleOfItsOwn() {
        when(moduleService.createModule("Java Basics", null)).thenReturn(new LearningModule("Java Basics"));

        ModuleDto module = moduleTools.createModule("Java Basics", null);

        assertThat(module.name()).isEqualTo("Java Basics");
    }

    @Test
    void renameModule_returnsTheRenamedModule() {
        when(moduleService.renameModule(MODULE_ID, "Collections")).thenReturn(new LearningModule("Collections"));

        ModuleDto module = moduleTools.renameModule(MODULE_ID, "Collections");

        assertThat(module.name()).isEqualTo("Collections");
    }
}
