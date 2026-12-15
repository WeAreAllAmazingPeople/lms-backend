package be.winx.lms_backend.class_group.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ClassGroupService {

    private static final Logger log = LoggerFactory.getLogger(ClassGroupService.class);

    private final ClassGroupRepository classGroupRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserService userService;
    private final CourseService courseService;

    public ClassGroupService(ClassGroupRepository classGroupRepository, EnrollmentRepository enrollmentRepository,
                             UserService userService, CourseService courseService) {
        this.classGroupRepository = classGroupRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userService = userService;
        this.courseService = courseService;
    }

    @Transactional
    @PreAuthorize("hasRole('COACH')")
    public ClassGroup createClassGroup(UUID userKeycloakId, CreateClassGroupRequest createClassGroupRequest) {
        log.info("createClassGroup called for keycloakId={}", userKeycloakId);

        User coach = userService.getUserByKeycloakId(userKeycloakId);

        if (classGroupRepository.existsByName(createClassGroupRequest.name())) {
            throw new ConflictException("A class-group with name " + createClassGroupRequest.name() + " already exists.");
        }

        ClassGroup createdClassGroup = classGroupRepository.save(new ClassGroup(createClassGroupRequest.name(), coach));

        log.info("New class group {} created", createdClassGroup.getId());

        return createdClassGroup;
    }

    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public ClassGroup getClassGroupById(UUID classGroupId) {
        log.info("getClassGroupById called for classGroupId={}", classGroupId);

        return classGroupRepository.findById(classGroupId)
                .orElseThrow(() -> NotFoundException.classGroupNotFound(classGroupId));
    }

    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<ClassGroup> getAllClassGroups() {
        log.info("getAllClassGroups called");

        return classGroupRepository.findAll();
    }

    @PreAuthorize("hasRole('STUDENT')")
    public List<ClassGroup> getMyClassGroups(UUID userKeycloakId) {
        log.info("getMyClassGroups called for keycloakId={}", userKeycloakId);

        User student = userService.getUserByKeycloakId(userKeycloakId);

        return enrollmentRepository.findClassGroupsByStudentId(student.getId());
    }

    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public ClassGroupOverview getClassGroupOverview(UUID userKeycloakId, UUID classGroupId) {
        log.info("getClassGroupOverview called for keycloakId={} and classGroupId={}", userKeycloakId, classGroupId);

        User user = userService.getUserByKeycloakId(userKeycloakId);
        ClassGroup classGroup = getClassGroupById(classGroupId);

        boolean isCoachOfClass = classGroup.hasCoach(user);
        boolean isStudentOfClass = enrollmentRepository.existsByStudentIdAndClassGroupId(user.getId(), classGroupId);

        if (!isCoachOfClass && !isStudentOfClass) {
            throw new ForbiddenException("User with keycloakId=" + userKeycloakId + " is not a member of classGroup with id=" + classGroupId + ".");
        }

        List<User> coaches = classGroup.getCoaches().stream()
                .sorted(Comparator.comparing(User::getDisplayName))
                .toList();
        List<User> students = enrollmentRepository.findStudentsByClassGroupId(classGroupId);

        return new ClassGroupOverview(classGroup.getId(), classGroup.getName(), coaches, students);
    }

    /**
     * The classes that follow a course, sorted by name: where the user can discuss its codelabs (CDD-2).
     * Coaches get every class of the course, students only the ones they are enrolled in
     * (docs/domain-rules.md §8).
     */
    @PreAuthorize("hasAnyRole('COACH', 'STUDENT')")
    public List<ClassGroup> getClassGroupsForCourse(UUID userKeycloakId, UUID courseId) {
        log.info("getClassGroupsForCourse called for keycloakId={} and courseId={}", userKeycloakId, courseId);

        courseService.getCourse(courseId);
        User user = userService.getUserByKeycloakId(userKeycloakId);

        return switch (user.getRole()) {
            case COACH -> classGroupRepository.findAllByCourseIdOrderByName(courseId);
            case STUDENT -> classGroupRepository.findAllByStudentIdAndCourseIdOrderByName(user.getId(), courseId);
            case ADMIN -> throw new ForbiddenException("User with keycloakId=" + userKeycloakId
                    + " is not allowed to view the classes of course with id=" + courseId + ".");
        };
    }
}