package be.winx.lms_backend.mcp;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AI-1: an MCP client talks JSON-RPC to POST /mcp, authenticated with the same Keycloak token as the REST API.
 */
class McpEndpointE2ETest extends E2ETestBase {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String keycloakIssuer;

    private McpTestClient mcp;

    @BeforeEach
    void setUp() {
        mcp = new McpTestClient(mockMvc);
    }

    /**
     * An MCP client without a token is refused and told where to find the protected-resource metadata,
     * which in turn names Keycloak as the place to log in (RFC 9728).
     */
    @Test
    void unauthenticatedClient_isRefusedAndCanDiscoverWhereToLogIn() throws Exception {
        mockMvc.perform(post("/mcp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                        .content(McpTestClient.rpc("tools/list", "{}")))
                .andExpectAll(
                        status().isUnauthorized(),
                        header().string(HttpHeaders.WWW_AUTHENTICATE, containsString(
                                "resource_metadata=\"http://localhost/.well-known/oauth-protected-resource\"")));

        mockMvc.perform(get("/.well-known/oauth-protected-resource"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.authorization_servers[0]").value(keycloakIssuer));
    }

    /**
     * The MCP happy path: initialize, list the tools, call one. A coach, because a coach sees every course;
     * which courses a student sees is tested in CourseAccessServiceTest and CourseVisibilityE2ETest.
     * The list holds exactly one tool for every functionality of the REST API (AI-1), except provisioning,
     * which runs on every MCP request, and the health check.
     */
    @Test
    void coach_canInitializeListToolsAndListCourses() throws Exception {
        courseRepository.save(new Course("Java Fundamentals"));
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        mcp.send(token, "initialize", """
                {"protocolVersion": "2025-06-18", "capabilities": {},
                 "clientInfo": {"name": "e2e-test", "version": "1.0"}}
                """)
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.serverInfo.name").value("lms-backend"));

        mcp.listTools(token)
                .andExpectAll(
                        jsonPath("$.result.tools[*].name").value(containsInAnyOrder(
                                // courses
                                "list_courses", "get_course", "create_course", "rename_course",
                                "list_course_modules", "get_course_module", "link_module_to_course",
                                "unlink_module_from_course", "list_course_submodules", "get_course_submodule",
                                "list_course_codelabs", "get_course_codelab",
                                // module, submodule and codelab library
                                "list_modules", "get_module", "create_module", "rename_module",
                                "list_submodules", "get_submodule", "create_submodule",
                                "link_submodule_to_module", "unlink_submodule_from_module",
                                "list_codelabs", "get_codelab", "create_codelab", "update_codelab",
                                "link_codelab_to_submodule", "unlink_codelab_from_submodule",
                                // classes and enrollment
                                "create_class_group", "list_class_groups", "list_my_class_groups", "get_class_group",
                                "link_course_to_class_group", "list_course_class_groups", "list_codelab_class_groups",
                                "enroll_in_class_group",
                                // discussion
                                "get_codelab_discussion", "create_codelab_post", "reply_to_post",
                                // progress
                                "update_codelab_progress", "get_my_course_progress",
                                // users
                                "get_my_profile", "update_my_profile", "get_user")),
                        jsonPath("$.result.tools[?(@.name == 'list_courses')].annotations.readOnlyHint").value(true));

        mcp.callTool(token, "list_courses", "{}")
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Java Fundamentals")));
    }

    /**
     * Someone who only uses an AI assistant never opens the web app, so POST /api/users/me never runs for them.
     * Their first MCP call must create their user, with the role from their token.
     */
    @Test
    void newUser_isProvisionedOnFirstToolCall() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        String token = bearerTokenFor(keycloakId, "student");

        mcp.callTool(token, "list_courses", "{}")
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(userRepository.findByKeycloakId(keycloakId))
                .get()
                .extracting(User::getRole)
                .isEqualTo(Role.STUDENT);
    }

    @Test
    void coach_canCreateCourseThroughMcp() throws Exception {
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        mcp.callTool(token, "create_course", """
                {"name": "Java Fundamentals"}""")
                .andExpect(jsonPath("$.result.isError").value(false));

        assertThat(courseRepository.findAll())
                .extracting(Course::getName)
                .containsExactly("Java Fundamentals");
    }

    /**
     * The role check lives in CourseService. Over MCP, its AccessDeniedException must come back
     * to the client as a tool error, and nothing may be created.
     */
    @Test
    void student_cannotCreateCourseThroughMcp() throws Exception {
        String token = bearerTokenFor(UUID.randomUUID(), "student");

        mcp.callTool(token, "create_course", """
                {"name": "Java Fundamentals"}""")
                .andExpectAll(
                        jsonPath("$.result.isError").value(true),
                        jsonPath("$.result.content[0].text").value(containsString(
                                "\"message\":\"You do not have permission to perform this action\"")));

        assertThat(courseRepository.findAll()).isEmpty();
    }
}
