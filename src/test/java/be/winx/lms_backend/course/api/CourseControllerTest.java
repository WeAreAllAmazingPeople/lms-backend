package be.winx.lms_backend.course.api;

import be.winx.lms_backend.common.config.SecurityConfig;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.course.service.CourseAccessService;
import be.winx.lms_backend.course.service.CourseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
@Import({SecurityConfig.class, CourseMapper.class})
class CourseControllerTest {

    private static final String VALID_BODY = """
            {"name": "Java Fundamentals"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private CourseAccessService courseAccessService;

    @Test
    void createCourse_asStudent_returns403() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_withBlankName_returns400() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   "}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("name"));

        verifyNoInteractions(courseService);
    }

    @Test
    void createCourse_withNameLongerThan255Characters_returns400() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + "a".repeat(256) + "\"}"))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("name"));

        verifyNoInteractions(courseService);
    }

    /** GET /api/courses reads the user's id from the token's subject: it must be a UUID. */
    private static final String USER_ID = UUID.randomUUID().toString();

    @Test
    void getCourses_asStudent_returns200() throws Exception {
        when(courseAccessService.getVisibleCourses(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/courses")
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk());
    }

    @Test
    void getCourses_asCoach_returns200() throws Exception {
        when(courseAccessService.getVisibleCourses(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/courses")
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_COACH"))))
                .andExpect(status().isOk());
    }

    @Test
    void updateCourse_asStudent_returns403() throws Exception {
        mockMvc.perform(put("/api/courses/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courseService);
    }

    @Test
    void updateCourse_withBlankName_returns400() throws Exception {
        mockMvc.perform(put("/api/courses/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "   "}
                                """))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("name"));

        verifyNoInteractions(courseService);
    }

    @Test
    void updateCourse_withNameLongerThan255Characters_returns400() throws Exception {
        mockMvc.perform(put("/api/courses/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_COACH")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + "a".repeat(256) + "\"}"))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$[0].field").value("name"));

        verifyNoInteractions(courseService);
    }

    @Test
    void getCourses_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courseAccessService);
    }

    @Test
    void getCourse_asStudentOutsideTheCourse_returns403() throws Exception {
        UUID courseId = UUID.randomUUID();
        when(courseAccessService.getVisibleCourse(any(), eq(courseId)))
                .thenThrow(new ForbiddenException("not allowed"));

        mockMvc.perform(get("/api/courses/{id}", courseId)
                        .with(jwt().jwt(token -> token.subject(USER_ID)).authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void getCourse_asAdmin_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(courseAccessService);
    }
}