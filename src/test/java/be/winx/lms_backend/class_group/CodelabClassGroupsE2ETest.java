package be.winx.lms_backend.class_group;

import be.winx.lms_backend.class_group.domain.ClassGroup;
import be.winx.lms_backend.class_group.repository.ClassGroupRepository;
import be.winx.lms_backend.codelab.domain.Codelab;
import be.winx.lms_backend.codelab.domain.SubmoduleCodelab;
import be.winx.lms_backend.codelab.repository.CodelabRepository;
import be.winx.lms_backend.codelab.repository.SubmoduleCodelabRepository;
import be.winx.lms_backend.common.E2ETestBase;
import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.course.repository.CourseRepository;
import be.winx.lms_backend.module.domain.CourseModule;
import be.winx.lms_backend.module.domain.LearningModule;
import be.winx.lms_backend.module.repository.CourseModuleRepository;
import be.winx.lms_backend.module.repository.ModuleRepository;
import be.winx.lms_backend.submodule.domain.ModuleSubmodule;
import be.winx.lms_backend.submodule.domain.Submodule;
import be.winx.lms_backend.submodule.repository.ModuleSubmoduleRepository;
import be.winx.lms_backend.submodule.repository.SubmoduleRepository;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy path for the classes that follow a codelab (a coach picks the class of a codelab discussion
 * outside a course, CDD-2).
 */
class CodelabClassGroupsE2ETest extends E2ETestBase {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ModuleRepository moduleRepository;

    @Autowired
    private CourseModuleRepository courseModuleRepository;

    @Autowired
    private SubmoduleRepository submoduleRepository;

    @Autowired
    private ModuleSubmoduleRepository moduleSubmoduleRepository;

    @Autowired
    private CodelabRepository codelabRepository;

    @Autowired
    private SubmoduleCodelabRepository submoduleCodelabRepository;

    @Autowired
    private ClassGroupRepository classGroupRepository;

    /**
     * The codelab is in two courses (in the second one even twice); a third course does not have it.
     * Every class of the first two courses follows it, each only once; the class of the third does not.
     */
    @Test
    void coach_getsEveryClassWhoseCourseContainsTheCodelab_sortedByName() throws Exception {
        User coach = userRepository.save(new User(UUID.randomUUID(), "Coach", "coach-" + UUID.randomUUID() + "@test.test", Role.COACH));
        Codelab codelab = codelabRepository.save(new Codelab("Group with streams", "Learn to use groupingBy.", null));

        Course java = courseWithCodelab("Java 2026", codelab);
        Course dotnet = courseWithCodelab("Dotnet 2026", codelab);
        addCodelab(dotnet, codelab, 1);
        Course python = courseRepository.save(new Course("Python 2026"));

        classGroupLinkedTo(coach, "JAVA_2026_11", java);
        classGroupLinkedTo(coach, "DOTNET_2026_11", dotnet);
        classGroupLinkedTo(coach, "ANOTHER_JAVA_2026_09", java);
        classGroupLinkedTo(coach, "PYTHON_2026_11", python);

        mockMvc.perform(get("/api/codelabs/{codelabId}/class-groups", codelab.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearerTokenFor(coach.getKeycloakId(), "coach")))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[*].name").value(contains("ANOTHER_JAVA_2026_09", "DOTNET_2026_11", "JAVA_2026_11")));
    }

    /** course → module → sub-module → codelab */
    private Course courseWithCodelab(String name, Codelab codelab) {
        Course course = courseRepository.save(new Course(name));
        addCodelab(course, codelab, 0);
        return course;
    }

    /** Links the codelab to the course through a new module, at {@code position} in the course. */
    private void addCodelab(Course course, Codelab codelab, int position) {
        LearningModule module = moduleRepository.save(new LearningModule("Module " + UUID.randomUUID()));
        Submodule submodule = submoduleRepository.save(new Submodule("Submodule " + UUID.randomUUID()));
        courseModuleRepository.save(new CourseModule(course, module, position));
        moduleSubmoduleRepository.save(new ModuleSubmodule(module, submodule, 0));
        submoduleCodelabRepository.save(new SubmoduleCodelab(submodule, codelab, 0));
    }

    private void classGroupLinkedTo(User coach, String name, Course course) {
        ClassGroup classGroup = new ClassGroup(name, coach);
        classGroup.linkCourse(course);
        classGroupRepository.save(classGroup);
    }
}
