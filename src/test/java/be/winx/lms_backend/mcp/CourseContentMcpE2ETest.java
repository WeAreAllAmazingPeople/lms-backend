package be.winx.lms_backend.mcp;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelab;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.module.domain.CourseModuleId;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
import be.winx.lms_backend.submodule.domain.ModuleSubmodule;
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
 * AI-1d: the happy path for the course content tools. A coach links a module to a course, reads the course's
 * modules and submodules (as lists and one by one) and codelabs, and unlinks the module again, all through POST /mcp.
 */
class CourseContentMcpE2ETest extends E2ETestBase {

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

    @Test
    void coach_canLinkModuleReadCourseContentAndUnlinkModule() throws Exception {
        Course course = courseRepository.save(new Course("Java Fundamentals"));
        LearningModule module = moduleRepository.save(new LearningModule("Java Basics"));
        Submodule submodule = submoduleRepository.save(new Submodule("Streams"));
        Codelab codelab = codelabRepository.save(new Codelab("Streams kata", "Filter and map a list", null));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 1));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, codelab, 1));
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        call(token, rpc(1, "tools/list", "{}"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.tools[*].name").value(hasItems(
                                "list_courses", "get_course", "create_course", "rename_course",
                                "list_course_modules", "get_course_module", "link_module_to_course",
                                "unlink_module_from_course", "list_course_submodules", "get_course_submodule",
                                "list_course_codelabs")),
                        jsonPath("$.result.tools[?(@.name == 'unlink_module_from_course')].annotations.destructiveHint")
                                .value(true));

        callTool(token, "link_module_to_course", """
                {"courseId": "%s", "moduleId": "%s"}""".formatted(course.getId(), module.getId()))
                .andExpect(jsonPath("$.result.isError").value(false));

        callTool(token, "list_course_modules", """
                {"courseId": "%s"}""".formatted(course.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Java Basics")));

        callTool(token, "list_course_submodules", """
                {"courseId": "%s", "moduleId": "%s"}""".formatted(course.getId(), module.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Streams")));

        callTool(token, "get_course_module", """
                {"courseId": "%s", "moduleId": "%s"}""".formatted(course.getId(), module.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Java Basics")));

        callTool(token, "get_course_submodule", """
                {"courseId": "%s", "submoduleId": "%s"}""".formatted(course.getId(), submodule.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Streams")));

        callTool(token, "list_course_codelabs", """
                {"courseId": "%s"}""".formatted(course.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Streams kata")));

        callTool(token, "unlink_module_from_course", """
                {"courseId": "%s", "moduleId": "%s"}""".formatted(course.getId(), module.getId()))
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(courseModuleRepository.existsById(new CourseModuleId(course.getId(), module.getId()))).isFalse();
        assertThat(moduleRepository.existsById(module.getId())).isTrue();
    }

    private ResultActions callTool(String token, String tool, String arguments) throws Exception {
        return call(token, rpc(1, "tools/call", """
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

    private static String rpc(int id, String method, String params) {
        return """
                {"jsonrpc": "2.0", "id": %d, "method": "%s", "params": %s}
                """.formatted(id, method, params);
    }
}