package be.winx.lms_backend.submodule.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.submodule.service.SubmoduleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ModuleSubmoduleController.class)
@Import({SecurityConfig.class, SubmoduleMapper.class})
class ModuleSubmoduleControllerTest {

    private static final String LIST_PATH = "/api/modules/{moduleId}/submodules";
    private static final String LINK_PATH = "/api/modules/{moduleId}/submodules/{submoduleId}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubmoduleService submoduleService;

    @Test
    void getSubmodulesForModule_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(LIST_PATH, UUID.randomUUID()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submoduleService);
    }

}
