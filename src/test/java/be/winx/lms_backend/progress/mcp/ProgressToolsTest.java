package be.winx.lms_backend.progress.mcp;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.progress.api.ProgressMapper;
import be.winx.lms_backend.progress.api.dto.CodelabProgressDto;
import be.winx.lms_backend.progress.api.dto.CourseProgressDto;
import be.winx.lms_backend.progress.domain.CodelabProgress;
import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.service.CourseProgress;
import be.winx.lms_backend.progress.service.ProgressService;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * The progress tools only pass the arguments on to {@link ProgressService} and map the result.
 * Who has progress and which status is valid is tested in ProgressServiceAuthorizationTest.
 */
@ExtendWith(MockitoExtension.class)
class ProgressToolsTest {

    private static final UUID COURSE_ID = UUID.randomUUID();
    private static final UUID CODELAB_ID = UUID.randomUUID();

    @Mock
    private ProgressService progressService;

    private ProgressTools progressTools;

    @BeforeEach
    void setUp() {
        progressTools = new ProgressTools(progressService, new ProgressMapper());
    }

    @Test
    void updateCodelabProgress_setsTheStatus() {
        User student = new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT);
        when(progressService.updateStatus(COURSE_ID, CODELAB_ID, ProgressStatus.DONE)).thenReturn(
                new CodelabProgress(student, new Codelab("Streams kata", "Filter and map", null), ProgressStatus.DONE));

        CodelabProgressDto progress = progressTools.updateCodelabProgress(COURSE_ID, CODELAB_ID, ProgressStatus.DONE);

        assertThat(progress.status()).isEqualTo(ProgressStatus.DONE);
    }

    @Test
    void getMyCourseProgress_returnsTheProgressOnEveryLevel() {
        UUID moduleId = UUID.randomUUID();
        UUID submoduleId = UUID.randomUUID();
        when(progressService.getMyCourseProgress(COURSE_ID)).thenReturn(new CourseProgress(1, 2, List.of(
                new CourseProgress.ModuleProgress(moduleId, 1, 2, List.of(
                        new CourseProgress.SubmoduleProgress(submoduleId, 1, 2, List.of(
                                new CourseProgress.CodelabStatus(CODELAB_ID, ProgressStatus.DONE))))))));

        CourseProgressDto progress = progressTools.getMyCourseProgress(COURSE_ID);

        assertThat(progress.done()).isEqualTo(1);
        assertThat(progress.total()).isEqualTo(2);
        assertThat(progress.modules()).singleElement().satisfies(module -> {
            assertThat(module.moduleId()).isEqualTo(moduleId);
            assertThat(module.submodules()).singleElement().satisfies(submodule ->
                    assertThat(submodule.codelabs()).singleElement().satisfies(codelab -> {
                        assertThat(codelab.codelabId()).isEqualTo(CODELAB_ID);
                        assertThat(codelab.status()).isEqualTo(ProgressStatus.DONE);
                    }));
        });
    }
}
