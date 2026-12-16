package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.progress.domain.ProgressStatus;
import be.winx.lms_backend.progress.repository.CourseProgressRow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The progress of one student on one course, on every level (PRO-1 to PRO-4, docs/domain-rules.md §6).
 * Each level counts its <b>distinct</b> codelabs: a codelab used in two submodules of the same module
 * counts once for each submodule, but only once for that module and once for the course.
 */
public record CourseProgress(int done, int total, List<ModuleProgress> modules) {

    public record ModuleProgress(UUID moduleId, int done, int total, List<SubmoduleProgress> submodules) {
    }

    public record SubmoduleProgress(UUID submoduleId, int done, int total, List<CodelabStatus> codelabs) {
    }

    public record CodelabStatus(UUID codelabId, ProgressStatus status) {
    }

    /**
     * Builds the progress tree from the rows of {@code CodelabProgressRepository#findCourseProgressRows}.
     */
    public static CourseProgress from(List<CourseProgressRow> rows) {
        // Step 1: rows → tree (module → submodule → codelab → status). Map keys are ids, so a
        // codelab that appears twice in the same submodule is only kept once.
        Map<UUID, Map<UUID, Map<UUID, ProgressStatus>>> tree = new LinkedHashMap<>();
        for (CourseProgressRow row : rows) {
            Map<UUID, Map<UUID, ProgressStatus>> submodules =
                    tree.computeIfAbsent(row.moduleId(), id -> new LinkedHashMap<>());
            if (row.submoduleId() == null) continue; // a module without submodules

            Map<UUID, ProgressStatus> codelabs =
                    submodules.computeIfAbsent(row.submoduleId(), id -> new LinkedHashMap<>());
            if (row.codelabId() == null) continue; // a submodule without codelabs

            codelabs.put(row.codelabId(), row.status() == null ? ProgressStatus.NOT_STARTED : row.status());
        }

        // Step 2: count per level. The codelabs of a level are collected in a map by id, so a
        // codelab shared by two submodules (or two modules) is counted once on the level above.
        Map<UUID, ProgressStatus> courseCodelabs = new LinkedHashMap<>();
        List<ModuleProgress> modules = new ArrayList<>();

        for (var module : tree.entrySet()) {
            Map<UUID, ProgressStatus> moduleCodelabs = new LinkedHashMap<>();
            List<SubmoduleProgress> submodules = new ArrayList<>();

            for (var submodule : module.getValue().entrySet()) {
                Map<UUID, ProgressStatus> codelabs = submodule.getValue();
                submodules.add(new SubmoduleProgress(
                        submodule.getKey(), countDone(codelabs), codelabs.size(), toCodelabStatuses(codelabs)));
                moduleCodelabs.putAll(codelabs);
            }

            modules.add(new ModuleProgress(
                    module.getKey(), countDone(moduleCodelabs), moduleCodelabs.size(), submodules));
            courseCodelabs.putAll(moduleCodelabs);
        }

        return new CourseProgress(countDone(courseCodelabs), courseCodelabs.size(), modules);
    }

    private static int countDone(Map<UUID, ProgressStatus> codelabs) {
        return (int) codelabs.values().stream().filter(ProgressStatus::isCompleted).count();
    }

    private static List<CodelabStatus> toCodelabStatuses(Map<UUID, ProgressStatus> codelabs) {
        return codelabs.entrySet().stream()
                .map(codelab -> new CodelabStatus(codelab.getKey(), codelab.getValue()))
                .toList();
    }
}
