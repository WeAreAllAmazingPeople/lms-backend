package be.winx.lms_backend.progress.service;

import be.winx.lms_backend.user.domain.User;

/** How many codelabs of the course of a class one student has done (only DONE counts, §6). */
public record StudentProgress(User student, int done, int total) {
}
