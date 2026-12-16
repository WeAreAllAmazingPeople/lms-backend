package be.winx.lms_backend.class_group.api;

import be.winx.lms_backend.class_group.api.dto.ClassGroupDto;
import be.winx.lms_backend.class_group.api.dto.ClassGroupOverviewDto;
import be.winx.lms_backend.class_group.api.dto.ClassMemberDto;
import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.service.ClassGroupOverview;
import be.winx.lms_backend.user.domain.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ClassGroupMapper {

    public ClassGroupDto toDto(ClassGroup classGroup) {
        return new ClassGroupDto(
                classGroup.getId(),
                classGroup.getName(),
                classGroup.getCourse() == null ? null : classGroup.getCourse().getId()
        );
    }

    public List<ClassGroupDto> toDto(List<ClassGroup> classGroups) {
        return classGroups
                .stream()
                .map(this::toDto)
                .toList();
    }

    public ClassGroupOverviewDto toOverviewDto(ClassGroupOverview overview) {
        return new ClassGroupOverviewDto(
                overview.id(),
                overview.name(),
                overview.coaches().stream().map(this::toMemberDto).toList(),
                overview.students().stream().map(this::toMemberDto).toList()
        );
    }

    private ClassMemberDto toMemberDto(User user) {
        return new ClassMemberDto(user.getId(), user.getDisplayName(), user.getEmail());
    }
}