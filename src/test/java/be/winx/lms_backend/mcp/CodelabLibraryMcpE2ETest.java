package be.winx.lms_backend.mcp;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelabId;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.module.domain.CourseModule;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
import be.winx.lms_backend.submodule.domain.ModuleSubmodule;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * The happy path for the codelab library tools, all through POST /mcp. A coach creates a codelab in a submodule
 * of a course, reads and updates it, reads it through the course, and unlinks and relinks it.
 */
class CodelabLibraryMcpE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private CodelabRepository codelabRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Autowired
    private SubmoduleCodelabRepository submoduleCodelabRepository;

    private McpTestClient mcp;

    @BeforeEach
    void setUp() {
        mcp = new McpTestClient(mockMvc);
    }

    @Test
    void coach_canManageCodelabsThroughMcp() throws Exception {
        Course course = courseRepository.save(new Course("Java Fundamentals"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Basics"));
        Submodule submodule = submoduleRepository.save(new Submodule("Streams"));
        courseModuleRepository.save(new CourseModule(course, module, 1));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 1));
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        mcp.callTool(token, "create_codelab", """
                {"name": "Streams kata", "description": "Filter and map a list",
                 "url": "https://example.com/streams", "submoduleId": "%s"}""".formatted(submodule.getId()))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(codelabRepository.findAll()).extracting(Codelab::getName).containsExactly("Streams kata");
        UUID codelabId = codelabRepository.findAll().getFirst().getId();
        SubmoduleCodelabId link = new SubmoduleCodelabId(submodule.getId(), codelabId);
        assertThat(submoduleCodelabRepository.existsById(link)).isTrue();

        mcp.callTool(token, "list_codelabs", """
                {"submoduleId": "%s"}""".formatted(submodule.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Streams kata")));

        mcp.callTool(token, "get_codelab", """
                {"codelabId": "%s"}""".formatted(codelabId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Filter and map a list")));

        mcp.callTool(token, "update_codelab", """
                {"codelabId": "%s", "name": "Collectors kata", "description": "Group a list"}""".formatted(codelabId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(codelabRepository.findById(codelabId)).get().satisfies(codelab -> {
            assertThat(codelab.getName()).isEqualTo("Collectors kata");
            assertThat(codelab.getDescription()).isEqualTo("Group a list");
            assertThat(codelab.getUrl()).isNull();
        });

        mcp.callTool(token, "get_course_codelab", """
                {"courseId": "%s", "codelabId": "%s"}""".formatted(course.getId(), codelabId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Collectors kata")));

        mcp.callTool(token, "unlink_codelab_from_submodule", """
                {"submoduleId": "%s", "codelabId": "%s"}""".formatted(submodule.getId(), codelabId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(submoduleCodelabRepository.existsById(link)).isFalse();
        assertThat(codelabRepository.existsById(codelabId)).isTrue();

        mcp.callTool(token, "link_codelab_to_submodule", """
                {"submoduleId": "%s", "codelabId": "%s"}""".formatted(submodule.getId(), codelabId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(submoduleCodelabRepository.existsById(link)).isTrue();
    }
}
