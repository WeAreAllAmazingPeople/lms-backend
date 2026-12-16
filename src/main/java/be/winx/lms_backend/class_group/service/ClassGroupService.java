package be.winx.lms_backend.class_group.service;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.domain.request.CreateClassGroupRequest;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.common.exception.ConflictException;
import be.winx.lms_backend.common.exception.ForbiddenException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.common.security.CoachOnly;
import be.winx.lms_backend.common.security.CoachOrStudent;
import be.winx.lms_backend.common.security.StudentOnly;
import be.winx.lms_backend.course.service.CourseService;
import be.winx.lms_backend.enrollment.repository.EnrollmentRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Validated
@Transactional(readOnly = true)
public class ClassGroupService {

    private static final Logger log = LoggerFactory.getLogger(ClassGroupService.class);

    private final ClassGroupRepository classGroupRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserService userService;
    private final CourseService courseService;
    /**
     * The repository and not {@code CodelabService}: that service needs {@code EnrollmentService},
     * which needs this service, so injecting it here would be a circular dependency.
     */
    private final CodelabRepository codelabRepository;

    public ClassGroupService(ClassGroupRepository classGroupRepository, EnrollmentRepository enrollmentRepository,
                             UserService userService, CourseService courseService,
                             CodelabRepository codelabRepository) {
        this.classGroupRepository = classGroupRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userService = userService;
        this.courseService = courseService;
        this.codelabRepository = codelabRepository;
    }

    /** Creates a class with the caller, a coach, as its first coach (domain-rules §4). */
    @Transactional
    @CoachOnly
    public ClassGroup createClassGroup(@Valid CreateClassGroupRequest createClassGroupRequest) {
        log.info("createClassGroup called");

        User coach = userService.getCurrentUser();

        if (!coach.hasRole(Role.COACH)) {
            throw new ForbiddenException("User with keycloakId=" + coach.getKeycloakId() + " is not allowed to create a class group.");
        }

        if (classGroupRepository.existsByName(createClassGroupRequest.name())) {
            throw new ConflictException("A class-group with name " + createClassGroupRequest.name() + " already exists.");
        }

        ClassGroup classGroup = new ClassGroup(createClassGroupRequest.name(), coach);
        if (createClassGroupRequest.courseId() != null) {
            classGroup.linkCourse(courseService.getCourse(createClassGroupRequest.courseId()));
        }
        ClassGroup createdClassGroup = classGroupRepository.save(classGroup);


        log.info("New class group {} created", createdClassGroup.getId());

        return createdClassGroup;
    }

    /** Links a course to a class. Only a coach <b>of that class</b> may do this (domain-rules §4). */
    // @Transactional here, not readonly, and Hibernate will save automatically
    @Transactional
    @CoachOnly
    public void linkCourse(UUID classGroupId, @NotNull(message = "Course is a required field.") UUID courseId) {
        log.info("linkCourse called for classGroupId={} and courseId={}", classGroupId, courseId);

        User user = userService.getCurrentUser();
        ClassGroup classGroup = getClassGroupById(classGroupId);

        if (!classGroup.hasCoach(user)) {
            throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId() + " is not a coach of classGroup with id=" + classGroupId + ".");
        }

        classGroup.linkCourse(courseService.getCourse(courseId));

        log.info("Course {} linked to class group {}", courseId, classGroupId);
    }

    @CoachOrStudent
    public ClassGroup getClassGroupById(UUID classGroupId) {
        log.info("getClassGroupById called for classGroupId={}", classGroupId);

        return classGroupRepository.findById(classGroupId)
                .orElseThrow(() -> NotFoundException.classGroupNotFound(classGroupId));
    }

    @CoachOrStudent
    public List<ClassGroup> getAllClassGroups() {
        log.info("getAllClassGroups called");

        return classGroupRepository.findAll();
    }

    /** The caller's classes: the ones a coach teaches, or the ones a student is enrolled in. */
    @CoachOrStudent
    public List<ClassGroup> getMyClassGroups() {
        log.info("getMyClassGroups called");

        User user = userService.getCurrentUser();

        return switch (user.getRole()) {
            case COACH -> classGroupRepository.findAllByCoachesIdOrderByName(user.getId());
            case STUDENT -> enrollmentRepository.findClassGroupsByStudentId(user.getId());
            case ADMIN -> throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId()
                    + " is not allowed to view their class groups.");
        };
    }

    /** The class and its members, for a coach or student of that class (domain-rules §5). */
    @CoachOrStudent
    public ClassGroupOverview getClassGroupOverview(UUID classGroupId) {
        log.info("getClassGroupOverview called for classGroupId={}", classGroupId);

        User user = userService.getCurrentUser();
        ClassGroup classGroup = getClassGroupById(classGroupId);

        boolean isCoachOfClass = classGroup.hasCoach(user);
        boolean isStudentOfClass = enrollmentRepository.existsByStudentIdAndClassGroupId(user.getId(), classGroupId);

        if (!isCoachOfClass && !isStudentOfClass) {
            throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId() + " is not a member of classGroup with id=" + classGroupId + ".");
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
    @CoachOrStudent
    public List<ClassGroup> getClassGroupsForCourse(UUID courseId) {
        log.info("getClassGroupsForCourse called for courseId={}", courseId);

        courseService.getCourse(courseId);
        User user = userService.getCurrentUser();

        return switch (user.getRole()) {
            case COACH -> classGroupRepository.findAllByCourseIdOrderByName(courseId);
            case STUDENT -> classGroupRepository.findAllByStudentIdAndCourseIdOrderByName(user.getId(), courseId);
            case ADMIN -> throw new ForbiddenException("User with keycloakId=" + user.getKeycloakId()
                    + " is not allowed to view the classes of course with id=" + courseId + ".");
        };
    }

    /**
     * The classes that follow a codelab, sorted by name: every class whose course contains it.
     * Lets a coach who opens a codelab outside a course pick the class whose discussion they
     * want to see (CDD-2). Coaches only: they may read every discussion.
     */
    @CoachOnly
    public List<ClassGroup> getClassGroupsForCodelab(UUID codelabId) {
        log.info("getClassGroupsForCodelab called for codelabId={}", codelabId);

        if (!codelabRepository.existsById(codelabId)) {
            throw NotFoundException.codelabNotFound(codelabId);
        }
        return classGroupRepository.findAllFollowingCodelabOrderByName(codelabId);
    }
}