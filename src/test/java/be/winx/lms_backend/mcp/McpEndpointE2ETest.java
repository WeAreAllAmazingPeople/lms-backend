package be.winx.lms_backend.mcp;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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

    /**
     * An MCP client without a token is refused and told where to find the protected-resource metadata,
     * which in turn names Keycloak as the place to log in (RFC 9728).
     */
    @Test
    void unauthenticatedClient_isRefusedAndCanDiscoverWhereToLogIn() throws Exception {
        mockMvc.perform(post("/mcp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                        .content(rpc(1, "tools/list", "{}")))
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
     */
    @Test
    void coach_canInitializeListToolsAndListCourses() throws Exception {
        courseRepository.save(new Course("Java Fundamentals"));
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        call(token, rpc(1, "initialize", """
                {"protocolVersion": "2025-06-18", "capabilities": {},
                 "clientInfo": {"name": "e2e-test", "version": "1.0"}}
                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.serverInfo.name").value("lms-backend"));

        call(token, rpc(2, "tools/list", "{}"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.tools[?(@.name == 'list_courses')].annotations.readOnlyHint").value(true));

        call(token, rpc(3, "tools/call", """
                {"name": "list_courses", "arguments": {}}
                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("Java Fundamentals")));
    }

    /**
     * Someone who only uses an AI assistant never opens the web app, so POST /api/users/me never runs for them.
     * Their first MCP call must create their user, with the role from their token.
     */
    @Test
    void newUser_isProvisionedOnFirstToolCall() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        String token = bearerTokenFor(keycloakId, "student");

        call(token, rpc(1, "tools/call", """
                {"name": "list_courses", "arguments": {}}
                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.isError").value(false));

        assertThat(userRepository.findByKeycloakId(keycloakId))
                .get()
                .extracting(User::getRole)
                .isEqualTo(Role.STUDENT);
    }

    @Test
    void coach_canCreateCourseThroughMcp() throws Exception {
        String token = bearerTokenFor(UUID.randomUUID(), "coach");

        call(token, rpc(1, "tools/call", """
                {"name": "create_course", "arguments": {"name": "Java Fundamentals"}}
                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.isError").value(false));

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

        call(token, rpc(1, "tools/call", """
                {"name": "create_course", "arguments": {"name": "Java Fundamentals"}}
                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.result.isError").value(true),
                        jsonPath("$.result.content[0].text").value(containsString(
                                "\"message\":\"You do not have permission to perform this action\"")));

        assertThat(courseRepository.findAll()).isEmpty();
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
