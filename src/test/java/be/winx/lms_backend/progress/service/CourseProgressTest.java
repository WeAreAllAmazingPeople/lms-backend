package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CourseProgressRow;
import be.winx.lms_backend.progress.service.CourseProgress.CodelabStatus;
import be.winx.lms_backend.progress.service.CourseProgress.ModuleProgress;
import be.winx.lms_backend.progress.service.CourseProgress.SubmoduleProgress;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The counting rules of docs/domain-rules.md §6, on the rows the progress query returns.
 */
class CourseProgressTest {

    private final UUID module = UUID.randomUUID();
    private final UUID otherModule = UUID.randomUUID();
    private final UUID submodule = UUID.randomUUID();
    private final UUID otherSubmodule = UUID.randomUUID();
    private final UUID codelab = UUID.randomUUID();
    private final UUID otherCodelab = UUID.randomUUID();

    @Test
    void from_countsOnlyDoneAsCompleted() {
        CourseProgress progress = CourseProgress.from(List.of(
                new CourseProgressRow(module, submodule, codelab, ProgressStatus.DONE),
                new CourseProgressRow(module, submodule, otherCodelab, ProgressStatus.FEEDBACK_NEEDED)));

        assertThat(progress.done()).isEqualTo(1);
        assertThat(progress.total()).isEqualTo(2);
    }

    @Test
    void from_withoutStoredStatus_isNotStarted() {
        CourseProgress progress = CourseProgress.from(List.of(
                new CourseProgressRow(module, submodule, codelab, null)));

        assertThat(progress.modules().getFirst().submodules().getFirst().codelabs())
                .containsExactly(new CodelabStatus(codelab, ProgressStatus.NOT_STARTED));
    }

    @Test
    void from_codelabInTwoSubmodulesOfOneModule_countsOncePerSubmoduleButOnceForModuleAndCourse() {
        CourseProgress progress = CourseProgress.from(List.of(
                new CourseProgressRow(module, submodule, codelab, ProgressStatus.DONE),
                new CourseProgressRow(module, otherSubmodule, codelab, ProgressStatus.DONE),
                new CourseProgressRow(module, otherSubmodule, otherCodelab, null)));

        ModuleProgress moduleProgress = progress.modules().getFirst();
        assertThat(moduleProgress.submodules())
                .extracting(SubmoduleProgress::done, SubmoduleProgress::total)
                .containsExactly(
                        tuple(1, 1),
                        tuple(1, 2));
        assertThat(moduleProgress.done()).isEqualTo(1);
        assertThat(moduleProgress.total()).isEqualTo(2);
        assertThat(progress.total()).isEqualTo(2);
    }

    @Test
    void from_codelabInTwoModules_countsOnceForCourse() {
        CourseProgress progress = CourseProgress.from(List.of(
                new CourseProgressRow(module, submodule, codelab, ProgressStatus.DONE),
                new CourseProgressRow(otherModule, otherSubmodule, codelab, ProgressStatus.DONE)));

        assertThat(progress.modules())
                .extracting(ModuleProgress::done, ModuleProgress::total)
                .containsOnly(tuple(1, 1));
        assertThat(progress.done()).isEqualTo(1);
        assertThat(progress.total()).isEqualTo(1);
    }

    @Test
    void from_emptyModuleAndSubmodule_areKeptWithZeroCodelabs() {
        CourseProgress progress = CourseProgress.from(List.of(
                new CourseProgressRow(module, null, null, null),
                new CourseProgressRow(otherModule, submodule, null, null)));

        assertThat(progress.modules())
                .extracting(ModuleProgress::moduleId, ModuleProgress::total)
                .containsExactly(
                        tuple(module, 0),
                        tuple(otherModule, 0));
        assertThat(progress.modules().get(1).submodules())
                .containsExactly(new SubmoduleProgress(submodule, 0, 0, List.of()));
        assertThat(progress.total()).isZero();
    }
}
