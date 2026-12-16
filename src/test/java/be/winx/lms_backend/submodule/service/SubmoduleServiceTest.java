package be.winx.lms_backend.submodule.service;

import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.service.ModuleService;
import be.winx.lms_backend.submodule.domain.ModuleSubmoduleId;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubmoduleServiceTest {

    @Mock
    private SubmoduleRepository submoduleRepository;

    @Mock
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Mock
    private ModuleService moduleService;

    @Mock
    private CourseService courseService;

    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private SubmoduleService submoduleService;

    @Test
    void createSubmodule_withoutModule_doesNotLinkTheSubmodule() {
        when(submoduleRepository.save(any(Submodule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        submoduleService.createSubmodule("Object-Oriented Programming", null);

        verifyNoInteractions(moduleService, moduleSubmoduleRepository);
    }

    @Test
    void linkSubmoduleToModule_whenAlreadyLinked_savesNothing() {
        UUID moduleId = UUID.randomUUID();
        UUID submoduleId = UUID.randomUUID();
        when(moduleService.getModule(moduleId)).thenReturn(new LearningModule("Java Fundamentals"));
        when(submoduleRepository.findById(submoduleId)).thenReturn(Optional.of(new Submodule("Generics")));
        when(moduleSubmoduleRepository.existsById(new ModuleSubmoduleId(moduleId, submoduleId))).thenReturn(true);

        submoduleService.linkSubmoduleToModule(moduleId, submoduleId);

        verify(moduleSubmoduleRepository, never()).save(any());
    }

    @Test
    void renameSubmodule_whenSubmoduleDoesNotExist_throwsNotFoundException() {
        UUID submoduleId = UUID.randomUUID();
        when(submoduleRepository.findById(submoduleId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> submoduleService.renameSubmodule(submoduleId, "Generics"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void linkSubmoduleToModule_whenSubmoduleDoesNotExist_throwsNotFoundException() {
        UUID moduleId = UUID.randomUUID();
        UUID submoduleId = UUID.randomUUID();
        when(moduleService.getModule(moduleId)).thenReturn(new LearningModule("Java Fundamentals"));
        when(submoduleRepository.findById(submoduleId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> submoduleService.linkSubmoduleToModule(moduleId, submoduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(moduleSubmoduleRepository);
    }

    @Test
    void getSubmodulesForModule_whenModuleDoesNotExist_throwsNotFoundException() {
        UUID moduleId = UUID.randomUUID();
        when(moduleService.getModule(moduleId)).thenThrow(NotFoundException.moduleNotFound(moduleId));

        assertThatThrownBy(() -> submoduleService.getSubmodulesForModule(moduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(submoduleRepository);
    }

    @Test
    void getSubmodulesForCourseModule_whenModuleIsNotInCourse_throwsNotFoundException() {
        UUID userKeycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID moduleId = UUID.randomUUID();
        when(moduleService.getModuleForCourse(courseId, moduleId))
                .thenThrow(NotFoundException.moduleNotFound(moduleId));

        assertThatThrownBy(() -> submoduleService.getSubmodulesForCourseModule(courseId, moduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(submoduleRepository);
    }

    @Test
    void getSubmodulesForCourse_whenCourseDoesNotExist_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenThrow(NotFoundException.courseNotFound(courseId));

        assertThatThrownBy(() -> submoduleService.getSubmodulesForCourse(courseId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(enrollmentService, submoduleRepository);
    }

    @Test
    void getSubmoduleForCourse_whenCourseDoesNotExist_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenThrow(NotFoundException.courseNotFound(courseId));

        assertThatThrownBy(() -> submoduleService.getSubmoduleForCourse(courseId, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(enrollmentService, submoduleRepository);
    }
}
