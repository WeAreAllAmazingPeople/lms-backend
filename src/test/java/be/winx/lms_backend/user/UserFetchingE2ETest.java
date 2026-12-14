package be.winx.lms_backend.user;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class UserFetchingE2ETest extends E2ETestBase {

    @Autowired
    private UserRepository userRepository;

    @Test
    void coach_getsExistingUser() throws Exception {
        User student = userRepository.save(new User(UUID.randomUUID(), "test", "test@test", Role.STUDENT));

        mockMvc.perform(get("/api/users/{userId}", student.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(UUID.randomUUID(), "coach"))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(student.getId().toString()),
                        jsonPath("$.displayName").value(student.getDisplayName()),
                        jsonPath("$.email").value(student.getEmail()),
                        jsonPath("$.role").value(student.getRole().toString())
                );
    }
}
