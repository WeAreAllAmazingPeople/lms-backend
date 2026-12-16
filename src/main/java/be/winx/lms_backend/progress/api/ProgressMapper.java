package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.progress.api.dto.CodelabProgressDto;
import be.winx.lms_backend.progress.api.dto.CodelabStatusDto;
import be.winx.lms_backend.progress.api.dto.CourseProgressDto;
import be.winx.lms_backend.progress.api.dto.ModuleProgressDto;
import be.winx.lms_backend.progress.api.dto.StudentProgressDto;
import be.winx.lms_backend.progress.api.dto.SubmoduleProgressDto;
import be.winx.lms_backend.progress.domain.CodelabProgress;
import be.winx.lms_backend.progress.service.CourseProgress;
import be.winx.lms_backend.progress.service.StudentProgress;
import org.springframework.stereotype.Component;

@Component
public class ProgressMapper {

    public CodelabProgressDto toDto(CodelabProgress progress) {
        return new CodelabProgressDto(
                progress.getCodelab().getId(),
                progress.getStatus(),
                progress.getUpdatedAt());
    }

    public StudentProgressDto toDto(StudentProgress progress) {
        return new StudentProgressDto(
                progress.student().getId(),
                progress.student().getDisplayName(),
                progress.done(),
                progress.total());
    }

    public CourseProgressDto toDto(CourseProgress progress) {
        return new CourseProgressDto(
                progress.done(),
                progress.total(),
                progress.modules().stream().map(this::toDto).toList());
    }

    private ModuleProgressDto toDto(CourseProgress.ModuleProgress module) {
        return new ModuleProgressDto(
                module.moduleId(),
                module.done(),
                module.total(),
                module.submodules().stream().map(this::toDto).toList());
    }

    private SubmoduleProgressDto toDto(CourseProgress.SubmoduleProgress submodule) {
        return new SubmoduleProgressDto(
                submodule.submoduleId(),
                submodule.done(),
                submodule.total(),
                submodule.codelabs().stream().map(this::toDto).toList());
    }

    private CodelabStatusDto toDto(CourseProgress.CodelabStatus codelab) {
        return new CodelabStatusDto(codelab.codelabId(), codelab.status());
    }
}
