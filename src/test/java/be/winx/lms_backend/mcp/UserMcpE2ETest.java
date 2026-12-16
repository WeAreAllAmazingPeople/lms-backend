package be.winx.lms_backend.mcp;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * The happy path for the user tools, all through POST /mcp. A student reads and changes their profile;
 * a coach then looks the student up.
 */
class UserMcpE2ETest extends E2ETestBase {

    @Autowired
    private UserRepository userRepository;

    private McpTestClient mcp;

    @BeforeEach
    void setUp() {
        mcp = new McpTestClient(mockMvc);
    }

    @Test
    void studentUpdatesTheirProfile_coachLooksThemUp() throws Exception {
        UUID studentKeycloakId = UUID.randomUUID();
        String studentToken = bearerTokenFor(studentKeycloakId, "student");
        String coachToken = bearerTokenFor(UUID.randomUUID(), "coach");

        mcp.callTool(studentToken, "get_my_profile", "{}")
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString(studentKeycloakId + "@test.test")));

        mcp.callTool(studentToken, "update_my_profile", """
                {"displayName": "Bloom of Domino", "email": "bloom@alfea.com"}""")
                .andExpect(jsonPath("$.result.isError").value(false));

        User student = userRepository.findByKeycloakId(studentKeycloakId).orElseThrow();
        assertThat(student.getDisplayName()).isEqualTo("Bloom of Domino");
        assertThat(student.getEmail()).isEqualTo("bloom@alfea.com");
        verify(keycloakUserService).updateProfile(studentKeycloakId, "Bloom of Domino", "bloom@alfea.com");

        mcp.callTool(coachToken, "get_user", """
                {"userId": "%s"}""".formatted(student.getId()))
                .andExpectAll(
                        jsonPath("$.result.isError").value(false),
                        jsonPath("$.result.content[0].text").value(containsString("Bloom of Domino")));
    }
}
