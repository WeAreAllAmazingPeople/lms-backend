package be.winx.lms_backend.codelab.mcp;

import be.winx.lms_backend.codelab.api.CodelabMapper;
import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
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
 * The codelab library tools only pass the arguments on to {@link CodelabService} and map the result.
 * Who may do what and which arguments are valid is tested in CodelabServiceGuardsTest; how a refusal reaches
 * the client in McpEndpointE2ETest.
 */
@ExtendWith(MockitoExtension.class)
class CodelabToolsTest {

    private static final UUID SUBMODULE_ID = UUID.randomUUID();
    private static final UUID CODELAB_ID = UUID.randomUUID();

    @Mock
    private CodelabService codelabService;

    private CodelabTools codelabTools;

    @BeforeEach
    void setUp() {
        codelabTools = new CodelabTools(codelabService, new CodelabMapper());
    }

    @Test
    void listCodelabs_withoutSubmodule_returnsEveryCodelabOfTheLibrary() {
        when(codelabService.getAllCodelabs()).thenReturn(List.of(
                new Codelab("FizzBuzz", "Print FizzBuzz", null), new Codelab("Streams kata", "Filter and map", null)));

        List<CodelabDto> codelabs = codelabTools.listCodelabs(null);

        assertThat(codelabs).extracting(CodelabDto::name).containsExactly("FizzBuzz", "Streams kata");
    }

    @Test
    void listCodelabs_withSubmodule_returnsOnlyThatSubmodulesCodelabs() {
        when(codelabService.getCodelabsForSubmodule(SUBMODULE_ID))
                .thenReturn(List.of(new Codelab("Streams kata", "Filter and map", null)));

        List<CodelabDto> codelabs = codelabTools.listCodelabs(SUBMODULE_ID);

        assertThat(codelabs).extracting(CodelabDto::name).containsExactly("Streams kata");
    }

    @Test
    void getCodelab_returnsTheCodelab() {
        when(codelabService.getCodelab(CODELAB_ID)).thenReturn(new Codelab("FizzBuzz", "Print FizzBuzz", null));

        CodelabDto codelab = codelabTools.getCodelab(CODELAB_ID);

        assertThat(codelab.name()).isEqualTo("FizzBuzz");
    }

    @Test
    void createCodelab_createsTheCodelabWithAllItsFields() {
        when(codelabService.createCodelab("FizzBuzz", "Print FizzBuzz", "https://example.com/fizzbuzz", SUBMODULE_ID))
                .thenReturn(new Codelab("FizzBuzz", "Print FizzBuzz", "https://example.com/fizzbuzz"));

        CodelabDto codelab = codelabTools.createCodelab(
                "FizzBuzz", "Print FizzBuzz", "https://example.com/fizzbuzz", SUBMODULE_ID);

        assertThat(codelab.name()).isEqualTo("FizzBuzz");
        assertThat(codelab.description()).isEqualTo("Print FizzBuzz");
        assertThat(codelab.url()).isEqualTo("https://example.com/fizzbuzz");
    }

    @Test
    void updateCodelab_updatesTheCodelab() {
        when(codelabService.updateCodelab(CODELAB_ID, "FizzBuzz 2", "Print more FizzBuzz", null))
                .thenReturn(new Codelab("FizzBuzz 2", "Print more FizzBuzz", null));

        CodelabDto codelab = codelabTools.updateCodelab(CODELAB_ID, "FizzBuzz 2", "Print more FizzBuzz", null);

        assertThat(codelab.name()).isEqualTo("FizzBuzz 2");
        assertThat(codelab.description()).isEqualTo("Print more FizzBuzz");
    }

    @Test
    void linkCodelabToSubmodule_linksTheCodelab() {
        codelabTools.linkCodelabToSubmodule(SUBMODULE_ID, CODELAB_ID);

        verify(codelabService).linkCodelabToSubmodule(SUBMODULE_ID, CODELAB_ID);
    }

    @Test
    void unlinkCodelabFromSubmodule_unlinksTheCodelab() {
        codelabTools.unlinkCodelabFromSubmodule(SUBMODULE_ID, CODELAB_ID);

        verify(codelabService).unlinkCodelabFromSubmodule(SUBMODULE_ID, CODELAB_ID);
    }
}
