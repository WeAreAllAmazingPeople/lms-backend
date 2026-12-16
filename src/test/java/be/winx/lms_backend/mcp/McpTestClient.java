package be.winx.lms_backend.mcp;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sends JSON-RPC requests to POST /mcp the way an MCP client does, for the MCP E2E tests.
 * <p>
 * A plain helper around the test's {@link MockMvc}, not a base class: it adds no Spring configuration, so the
 * E2E tests that use it keep sharing one application context.
 */
final class McpTestClient {

    private final MockMvc mockMvc;

    McpTestClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    /** Sends one JSON-RPC request with the given Authorization header value and leaves the checks to the caller. */
    ResultActions send(String token, String method, String params) throws Exception {
        return mockMvc.perform(post("/mcp")
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .content(rpc(method, params)));
    }

    ResultActions listTools(String token) throws Exception {
        return send(token, "tools/list", "{}").andExpect(status().isOk());
    }

    /**
     * Calls a tool. A refused or failed call is still HTTP 200: check {@code $.result.isError} and the
     * text in {@code $.result.content[0].text}.
     */
    ResultActions callTool(String token, String tool, String arguments) throws Exception {
        return send(token, "tools/call", """
                {"name": "%s", "arguments": %s}""".formatted(tool, arguments))
                .andExpect(status().isOk());
    }

    static String rpc(String method, String params) {
        return """
                {"jsonrpc": "2.0", "id": 1, "method": "%s", "params": %s}
                """.formatted(method, params);
    }
}
