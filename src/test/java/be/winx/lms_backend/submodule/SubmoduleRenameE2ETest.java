package be.winx.lms_backend.submodule;

import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.ModuleRepository;
import be.winx.lms_backend.submodule.domain.ModuleSubmodule;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path: a coach changes the name of a submodule,
 * and the module shows the new name when it is loaded again.
 */
class SubmoduleRenameE2ETest extends E2ETestBase {

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void coach_canRenameSubmodule() throws Exception {
        LearningModule module = moduleRepository.save(new LearningModule("Java Fundamentals"));
        Submodule submodule = submoduleRepository.save(new Submodule("Collections"));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 0));
        User coachUser = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        String coach = bearerTokenFor(coachUser.getKeycloakId(), "coach");

        mockMvc.perform(put("/api/submodules/{id}", submodule.getId())
                        .header(HttpHeaders.AUTHORIZATION, coach)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Collections and Generics"}
                                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(submodule.getId().toString()),
                        jsonPath("$.name").value("Collections and Generics"));

        mockMvc.perform(get("/api/modules/{moduleId}/submodules", module.getId())
                        .header(HttpHeaders.AUTHORIZATION, coach))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[0].name").value("Collections and Generics"));
    }
}
