package be.winx.lms_backend.post.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.post.service.PostService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CodelabPostController.class)
@Import({SecurityConfig.class, PostMapper.class})
class CodelabPostControllerTest {

    private static final String POSTS_URL = "/api/class-groups/{classGroupId}/codelabs/{codelabId}/posts";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostService postService;

    @Test
    void getDiscussion_asAdmin_returns403() throws Exception {
        mockMvc.perform(get(POSTS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(postService);
    }

    @Test
    void createPost_asAdmin_returns403() throws Exception {
        mockMvc.perform(post(POSTS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "Does anyone understand part 2?"}
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(postService);
    }

    @Test
    void createPost_withBlankContent_returns400() throws Exception {
        mockMvc.perform(post(POSTS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "   "}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("content"));

        verifyNoInteractions(postService);
    }

    @Test
    void createPost_withTooLongContent_returns400() throws Exception {
        mockMvc.perform(post(POSTS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "%s"}
                                """.formatted("a".repeat(1001))))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("content"));

        verifyNoInteractions(postService);
    }

    @Test
    void createPost_withUnknownMood_returns400() throws Exception {
        mockMvc.perform(post(POSTS_URL, UUID.randomUUID(), UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "Does anyone understand part 2?", "mood": "SLEEPY"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(postService);
    }
}
