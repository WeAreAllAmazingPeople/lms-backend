package be.winx.lms_backend.codelab.mcp;

import be.winx.lms_backend.codelab.api.CodelabMapper;
import be.winx.lms_backend.codelab.api.dto.CodelabDto;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.service.CodelabService;
import be.winx.lms_backend.common.exception.NotFoundException;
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
class CourseCodelabToolsTest {

    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID SUBMODULE_ID = UUID.randomUUID();

    @Mock
    private CodelabService codelabService;

    private CourseCodelabTools courseCodelabTools;

    @BeforeEach
    void setUp() {
        courseCodelabTools = new CourseCodelabTools(codelabService, new CodelabMapper());
    }

    @Test
    void listCourseCodelabs_withoutSubmodule_returnsAllCodelabsOfTheCourse() {
        when(codelabService.getCodelabsForCourse(COURSE_ID))
                .thenReturn(List.of(new Codelab("FizzBuzz", "Print FizzBuzz", "https://example.com/fizzbuzz")));

        List<CodelabDto> codelabs = courseCodelabTools.listCourseCodelabs(COURSE_ID, null);

        assertThat(codelabs).singleElement().satisfies(codelab -> {
            assertThat(codelab.name()).isEqualTo("FizzBuzz");
            assertThat(codelab.description()).isEqualTo("Print FizzBuzz");
            assertThat(codelab.url()).isEqualTo("https://example.com/fizzbuzz");
        });
    }

    @Test
    void listCourseCodelabs_withSubmodule_returnsOnlyThatSubmodulesCodelabs() {
        when(codelabService.getCodelabsForCourseSubmodule(COURSE_ID, SUBMODULE_ID))
                .thenReturn(List.of(new Codelab("Streams kata", "Filter and map", null)));

        List<CodelabDto> codelabs = courseCodelabTools.listCourseCodelabs(COURSE_ID, SUBMODULE_ID);

        assertThat(codelabs).extracting(CodelabDto::name).containsExactly("Streams kata");
    }

    @Test
    void listCourseCodelabs_whenTheServiceRefuses_passesTheExceptionOn() {
        NotFoundException notFound = NotFoundException.submoduleNotFound(SUBMODULE_ID);
        when(codelabService.getCodelabsForCourseSubmodule(COURSE_ID, SUBMODULE_ID)).thenThrow(notFound);

        assertThatThrownBy(() -> courseCodelabTools.listCourseCodelabs(COURSE_ID, SUBMODULE_ID)).isSameAs(notFound);
    }

    @Test
    void getCourseCodelab_returnsTheCodelabOfTheCourse() {
        UUID codelabId = UUID.randomUUID();
        when(codelabService.getCodelabByIdForCourse(COURSE_ID, codelabId))
                .thenReturn(new Codelab("Streams kata", "Filter and map", null));

        CodelabDto codelab = courseCodelabTools.getCourseCodelab(COURSE_ID, codelabId);

        assertThat(codelab.name()).isEqualTo("Streams kata");
    }
}
