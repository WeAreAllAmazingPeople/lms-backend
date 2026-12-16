package be.winx.lms_backend.progress.domain;

/**
 * The status a student gives a codelab (PRO-1). A codelab without stored progress is NOT_STARTED.
 */
public enum ProgressStatus {
    NOT_STARTED,
    BUSY,
    FEEDBACK_NEEDED,
    STUCK,
    TESTING,
    REFACTORING,
    DONE;

    /**
     * Only DONE counts as completed when calculating percentages (docs/domain-rules.md §6).
     */
    public boolean isCompleted() {
        return this == DONE;
    }
}
