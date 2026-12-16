-- Progress of a student on a codelab (PRO-1, see docs/domain-rules.md §6).
-- Progress belongs to (student, codelab), not to a class or course: a codelab that is used in
-- several submodules or courses is marked done once, everywhere.
-- No row means "not started": rows are only created when a student picks a status.
-- Percentages are calculated from these rows, never stored.

CREATE TABLE codelab_progress
(
    id         UUID PRIMARY KEY,
    student_id UUID                     NOT NULL,
    codelab_id UUID                     NOT NULL,
    status     VARCHAR(20)              NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_codelab_progress_users FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_codelab_progress_codelabs FOREIGN KEY (codelab_id) REFERENCES codelabs (id),
    -- One status per student per codelab. The index behind this constraint also serves
    -- "all progress of student X", because student_id is its first column.
    CONSTRAINT uq_codelab_progress_student_codelab UNIQUE (student_id, codelab_id)
);

-- PostgreSQL does not index foreign keys automatically; this serves "progress on codelab X".
CREATE INDEX idx_codelab_progress_codelab_id ON codelab_progress (codelab_id);
