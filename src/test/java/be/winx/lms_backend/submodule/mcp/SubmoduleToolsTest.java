package be.winx.lms_backend.submodule.mcp;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The submodule library tools only pass the arguments on to {@link SubmoduleService} and map the result.
 * Who may do what and which arguments are valid is tested in SubmoduleServiceGuardsTest; how a refusal reaches
 * the client in McpEndpointE2ETest.
 */
@ExtendWith(MockitoExtension.class)
class SubmoduleToolsTest {

    private static final UUID MODULE_ID = UUID.randomUUID();
    private static final UUID SUBMODULE_ID = UUID.randomUUID();

    @Mock
    private SubmoduleService submoduleService;

    private SubmoduleTools submoduleTools;

    @BeforeEach
    void setUp() {
        submoduleTools = new SubmoduleTools(submoduleService, new SubmoduleMapper());
    }

    @Test
    void listSubmodules_withoutModule_returnsEverySubmoduleOfTheLibrary() {
        when(submoduleService.getAllSubmodules())
                .thenReturn(List.of(new Submodule("Generics"), new Submodule("Streams")));

        List<SubmoduleDto> submodules = submoduleTools.listSubmodules(null);

        assertThat(submodules).extracting(SubmoduleDto::name).containsExactly("Generics", "Streams");
    }

    @Test
    void listSubmodules_withModule_returnsOnlyThatModulesSubmodules() {
        when(submoduleService.getSubmodulesForModule(MODULE_ID)).thenReturn(List.of(new Submodule("Streams")));

        List<SubmoduleDto> submodules = submoduleTools.listSubmodules(MODULE_ID);

        assertThat(submodules).extracting(SubmoduleDto::name).containsExactly("Streams");
    }

    @Test
    void getSubmodule_returnsTheSubmodule() {
        when(submoduleService.getSubmodule(SUBMODULE_ID)).thenReturn(new Submodule("Streams"));

        SubmoduleDto submodule = submoduleTools.getSubmodule(SUBMODULE_ID);

        assertThat(submodule.name()).isEqualTo("Streams");
    }

    @Test
    void createSubmodule_withModule_createsTheSubmoduleInThatModule() {
        when(submoduleService.createSubmodule("Streams", MODULE_ID)).thenReturn(new Submodule("Streams"));

        SubmoduleDto submodule = submoduleTools.createSubmodule("Streams", MODULE_ID);

        assertThat(submodule.name()).isEqualTo("Streams");
    }

    @Test
    void createSubmodule_withoutModule_createsASubmoduleOfItsOwn() {
        when(submoduleService.createSubmodule("Streams", null)).thenReturn(new Submodule("Streams"));

        SubmoduleDto submodule = submoduleTools.createSubmodule("Streams", null);

        assertThat(submodule.name()).isEqualTo("Streams");
    }

    @Test
    void linkSubmoduleToModule_linksTheSubmodule() {
        submoduleTools.linkSubmoduleToModule(MODULE_ID, SUBMODULE_ID);

        verify(submoduleService).linkSubmoduleToModule(MODULE_ID, SUBMODULE_ID);
    }

    @Test
    void unlinkSubmoduleFromModule_unlinksTheSubmodule() {
        submoduleTools.unlinkSubmoduleFromModule(MODULE_ID, SUBMODULE_ID);

        verify(submoduleService).unlinkSubmoduleFromModule(MODULE_ID, SUBMODULE_ID);
    }
}
