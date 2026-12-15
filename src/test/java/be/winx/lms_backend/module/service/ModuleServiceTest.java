package be.winx.lms_backend.module.service;

import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.module.domain.CourseModuleId;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModuleServiceTest {

    @Mock
    private ModuleRepository moduleRepository;

    @Mock
    private CourseModuleRepository courseModuleRepository;

    @Mock
    private CourseService courseService;

    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private ModuleService moduleService;

    @Test
    void createModule_withoutCourse_doesNotLinkTheModule() {
        when(moduleRepository.save(any(LearningModule.class))).thenAnswer(invocation -> invocation.getArgument(0));

        moduleService.createModule("Java Fundamentals", null);

        verifyNoInteractions(courseService, courseModuleRepository);
    }

    @Test
    void linkModuleToCourse_whenAlreadyLinked_savesNothing() {
        UUID courseId = UUID.randomUUID();
        UUID moduleId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenReturn(new Course("Java"));
        when(moduleRepository.findById(moduleId)).thenReturn(Optional.of(new LearningModule("Java Fundamentals")));
        when(courseModuleRepository.existsById(new CourseModuleId(courseId, moduleId))).thenReturn(true);

        moduleService.linkModuleToCourse(courseId, moduleId);

        verify(courseModuleRepository, never()).save(any());
    }

    @Test
    void linkModuleToCourse_whenModuleDoesNotExist_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        UUID moduleId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenReturn(new Course("Java"));
        when(moduleRepository.findById(moduleId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> moduleService.linkModuleToCourse(courseId, moduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(courseModuleRepository);
    }

    @Test
    void getModulesForCourse_whenCourseDoesNotExist_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenThrow(NotFoundException.courseNotFound(courseId));

        assertThatThrownBy(() -> moduleService.getModulesForCourse(UUID.randomUUID(), courseId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(enrollmentService, moduleRepository);
    }

    @Test
    void getModuleForCourse_whenModuleIsNotInCourse_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        UUID moduleId = UUID.randomUUID();
        when(courseModuleRepository.existsById(new CourseModuleId(courseId, moduleId))).thenReturn(false);

        assertThatThrownBy(() -> moduleService.getModuleForCourse(UUID.randomUUID(), courseId, moduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(moduleRepository);
    }

    @Test
    void getModuleForCourse_whenUserMayNotViewCourse_throwsForbiddenBeforeLookingForTheModule() {
        UUID userKeycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        doThrow(new ForbiddenException("Not allowed to view this course"))
                .when(enrollmentService).assertCanViewCourse(userKeycloakId, courseId);

        assertThatThrownBy(() -> moduleService.getModuleForCourse(userKeycloakId, courseId, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(courseModuleRepository, moduleRepository);
    }

    @Test
    void renameModule_whenModuleDoesNotExist_throwsNotFoundException() {
        UUID moduleId = UUID.randomUUID();
        when(moduleRepository.findById(moduleId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> moduleService.renameModule(moduleId, "Java Advanced"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(moduleId.toString());
    }
}
