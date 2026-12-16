package be.winx.lms_backend.submodule.domain;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * A part of a module, e.g. "Object-Oriented Programming".
 * <p>
 * A submodule exists on its own: it can be linked to zero, one or several modules
 * through {@link ModuleSubmodule} (see docs/domain-rules.md §3).
 */
@Entity
@Table(name = "submodules")
public class Submodule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    protected Submodule() {
    }

    public Submodule(String name) {
        this.name = name;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void rename(String name) {
        this.name = name;
    }
}
