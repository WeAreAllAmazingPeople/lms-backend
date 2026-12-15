package be.winx.lms_backend.progress.api;

import be.winx.lms_backend.progress.api.dto.CodelabProgressDto;
import be.winx.lms_backend.progress.domain.CodelabProgress;
import org.springframework.stereotype.Component;

@Component
public class ProgressMapper {

    public CodelabProgressDto toDto(CodelabProgress progress) {
        return new CodelabProgressDto(
                progress.getCodelab().getId(),
                progress.getStatus(),
                progress.getUpdatedAt());
    }
}
