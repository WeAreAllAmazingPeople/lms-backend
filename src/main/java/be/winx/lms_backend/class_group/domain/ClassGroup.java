package be.winx.lms_backend.class_group.domain;

import be.winx.lms_backend.course.domain.Course;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import jakarta.persistence.*;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "class_groups")
public class ClassGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "class_group_coaches",
            joinColumns = @JoinColumn(name = "class_group_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> coaches = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    protected ClassGroup() {}

    public ClassGroup(String name, User coach) {
        this.name = name;
        assignCoach(coach);
    }

    private void assignCoach(User coach) {
        if (coach == null) throw new IllegalArgumentException("The provided coach cannot be null.");
        if (!coach.hasRole(Role.COACH)) throw new IllegalArgumentException("The provided user is not a coach.");

        coaches.add(coach);
    }

    public boolean hasCoach(User user) {
        // Compare ids: User has no equals(), and a coach can be a Hibernate proxy.
        return coaches.stream().anyMatch(coach -> coach.getId().equals(user.getId()));
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<User> getCoaches() {
        return Collections.unmodifiableSet(coaches);
    }

    /**
     * The course of this class, or null when no course is linked yet (docs/domain-rules.md §4).
     */
    public @Nullable Course getCourse() {
        return course;
    }

    public void linkCourse(Course course) {
        if (course == null) throw new IllegalArgumentException("The provided course cannot be null.");
        this.course = course;
    }
}