package be.winx.lms_backend.codelab.service;

import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelabId;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.service.EnrollmentService;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.service.SubmoduleService;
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
class CodelabServiceTest {

    @Mock
    private CodelabRepository codelabRepository;

    @Mock
    private SubmoduleCodelabRepository submoduleCodelabRepository;

    @Mock
    private SubmoduleService submoduleService;

    @Mock
    private CourseService courseService;

    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private CodelabService codelabService;

    @Test
    void createCodelab_withoutSubmodule_doesNotLinkTheCodelab() {
        when(codelabRepository.save(any(Codelab.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        codelabService.createCodelab("Create a class", "Learn how to create a class.", null, null);

        verifyNoInteractions(submoduleService, submoduleCodelabRepository);
    }

    @Test
    void linkCodelabToSubmodule_whenAlreadyLinked_savesNothing() {
        UUID submoduleId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        when(submoduleService.getSubmodule(submoduleId)).thenReturn(new Submodule("Object-Oriented Programming"));
        when(codelabRepository.findById(codelabId))
                .thenReturn(Optional.of(new Codelab("Create a class", "Learn how to create a class.", null)));
        when(submoduleCodelabRepository.existsById(new SubmoduleCodelabId(submoduleId, codelabId))).thenReturn(true);

        codelabService.linkCodelabToSubmodule(submoduleId, codelabId);

        verify(submoduleCodelabRepository, never()).save(any());
    }

    @Test
    void linkCodelabToSubmodule_whenCodelabDoesNotExist_throwsNotFoundException() {
        UUID submoduleId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        when(submoduleService.getSubmodule(submoduleId)).thenReturn(new Submodule("Object-Oriented Programming"));
        when(codelabRepository.findById(codelabId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabService.linkCodelabToSubmodule(submoduleId, codelabId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(submoduleCodelabRepository);
    }

    @Test
    void getCodelabsForSubmodule_whenSubmoduleDoesNotExist_throwsNotFoundException() {
        UUID submoduleId = UUID.randomUUID();
        when(submoduleService.getSubmodule(submoduleId)).thenThrow(NotFoundException.submoduleNotFound(submoduleId));

        assertThatThrownBy(() -> codelabService.getCodelabsForSubmodule(submoduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(codelabRepository);
    }

    @Test
    void getCodelabsForCourseSubmodule_whenSubmoduleIsNotInCourse_throwsNotFoundException() {
        UUID userKeycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID submoduleId = UUID.randomUUID();
        when(submoduleService.getSubmoduleForCourse(courseId, submoduleId))
                .thenThrow(NotFoundException.submoduleNotFound(submoduleId));

        assertThatThrownBy(() -> codelabService.getCodelabsForCourseSubmodule(courseId, submoduleId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(codelabRepository);
    }

    @Test
    void getCodelabsForCourse_whenCourseDoesNotExist_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        when(courseService.getCourse(courseId)).thenThrow(NotFoundException.courseNotFound(courseId));

        assertThatThrownBy(() -> codelabService.getCodelabsForCourse(courseId))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(enrollmentService, codelabRepository);
    }

    @Test
    void updateCodelab_whenCodelabDoesNotExist_throwsNotFoundException() {
        UUID codelabId = UUID.randomUUID();
        when(codelabRepository.findById(codelabId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codelabService.updateCodelab(
                codelabId, "Create a record", "Learn how to create a record.", null))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(codelabId.toString());
    }

    @Test
    void getCodelabByIdForCourse_whenCodelabIsNotInCourse_throwsNotFoundException() {
        UUID courseId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        when(codelabRepository.existsByIdAndCourseId(codelabId, courseId)).thenReturn(false);

        assertThatThrownBy(() -> codelabService.getCodelabByIdForCourse(courseId, codelabId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(codelabId.toString());

        verify(codelabRepository, never()).findById(any());
    }

    @Test
    void getCodelabByIdForCourse_whenUserMayNotViewCourse_throwsForbiddenException() {
        UUID userKeycloakId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        doThrow(new ForbiddenException("Not allowed to view course."))
                .when(enrollmentService).assertCanViewCourse(courseId);

        assertThatThrownBy(() -> codelabService.getCodelabByIdForCourse(courseId, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(codelabRepository);
    }

    @Test
    void getCodelabOfClass_whenCodelabIsNotInCourseOfClass_throwsNotFoundException() {
        UUID classGroupId = UUID.randomUUID();
        UUID codelabId = UUID.randomUUID();
        when(codelabRepository.findById(codelabId)).thenReturn(Optional.of(new Codelab("Streams", "Learn streams.", null)));
        when(codelabRepository.existsByIdAndClassGroupId(codelabId, classGroupId)).thenReturn(false);

        assertThatThrownBy(() -> codelabService.getCodelabOfClass(classGroupId, codelabId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Codelab with Id " + codelabId + " not found.");
    }
}
