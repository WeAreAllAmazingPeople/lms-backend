package be.winx.lms_backend.mcp;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.module.domain.CourseModuleId;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
import be.winx.lms_backend.submodule.domain.ModuleSubmoduleId;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The happy path for the module and submodule library tools, all through POST /mcp. A coach creates a module in
 * a course, reads and renames it, creates a submodule in that module, reads it, and unlinks and relinks it.
 */
class ModuleLibraryMcpE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Test
    void coach_canManageModulesAndSubmodulesThroughMcp() throws Exception {
        Course course = courseRepository.save(new Course("Java Fundamentals"));
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        call(token, rpc("tools/list", "{}"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.tools[*].name").value(hasItems(
                                "list_modules", "get_module", "create_module", "rename_module",
                                "list_submodules", "get_submodule", "create_submodule",
                                "link_submodule_to_module", "unlink_submodule_from_module")),
                        jsonPath("$.result.tools[?(@.name == 'unlink_submodule_from_module')].annotations.destructiveHint")
                                .value(true));

        // Modules
        callTool(token, "create_module", """
                {"name": "Java Basics", "courseId": "%s"}""".formatted(course.getId()))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(moduleRepository.findAll()).extracting(LearningModule::getName).containsExactly("Java Basics");
        UUID moduleId = moduleRepository.findAll().getFirst().getId();
        assertThat(courseModuleRepository.existsById(new CourseModuleId(course.getId(), moduleId))).isTrue();

        callTool(token, "list_modules", "{}")
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Java Basics")));

        callTool(token, "get_module", """
                {"moduleId": "%s"}""".formatted(moduleId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString(moduleId.toString())));

        callTool(token, "rename_module", """
                {"moduleId": "%s", "name": "Collections"}""".formatted(moduleId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Collections")));

        assertThat(moduleRepository.findById(moduleId)).get()
                .extracting(LearningModule::getName).isEqualTo("Collections");

        // Submodules
        callTool(token, "create_submodule", """
                {"name": "Streams", "moduleId": "%s"}""".formatted(moduleId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(submoduleRepository.findAll()).extracting(Submodule::getName).containsExactly("Streams");
        UUID submoduleId = submoduleRepository.findAll().getFirst().getId();
        ModuleSubmoduleId link = new ModuleSubmoduleId(moduleId, submoduleId);
        assertThat(moduleSubmoduleRepository.existsById(link)).isTrue();

        callTool(token, "list_submodules", """
                {"moduleId": "%s"}""".formatted(moduleId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Streams")));

        callTool(token, "get_submodule", """
                {"submoduleId": "%s"}""".formatted(submoduleId))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString(submoduleId.toString())));

        callTool(token, "unlink_submodule_from_module", """
                {"moduleId": "%s", "submoduleId": "%s"}""".formatted(moduleId, submoduleId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(moduleSubmoduleRepository.existsById(link)).isFalse();
        assertThat(submoduleRepository.existsById(submoduleId)).isTrue();

        callTool(token, "link_submodule_to_module", """
                {"moduleId": "%s", "submoduleId": "%s"}""".formatted(moduleId, submoduleId))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(moduleSubmoduleRepository.existsById(link)).isTrue();
    }

    private ResultActions callTool(String token, String tool, String arguments) throws Exception {
        return call(token, rpc("tools/call", """
                {"name": "%s", "arguments": %s}""".formatted(tool, arguments)))
                .andExpect(status().isOk());
    }

    private ResultActions call(String token, String body) throws Exception {
        return mockMvc.perform(post("/mcp")
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .content(body));
    }

    private static String rpc(String method, String params) {
        return """
                {"jsonrpc": "2.0", "id": 1, "method": "%s", "params": %s}
                """.formatted(method, params);
    }
}
