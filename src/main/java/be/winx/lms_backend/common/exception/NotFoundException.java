package be.winx.lms_backend.common.exception;

import java.util.UUID;

public class NotFoundException extends RuntimeException {
    private NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException userNotFoundByKeycloakId(UUID keycloakId) {
        return new NotFoundException("User with keycloakId " + keycloakId + " not found.");
    }

    public static NotFoundException userNotFoundById(UUID id) {
        return new NotFoundException("User with id " + id + " not found.");
    }

    public static NotFoundException moduleNotFound(UUID moduleId) {
        return new NotFoundException("Module with Id " + moduleId + " not found.");
    }

    public static NotFoundException submoduleNotFound(UUID submoduleId) {
        return new NotFoundException("Submodule with Id " + submoduleId + " not found.");
    }

    public static NotFoundException codelabNotFound(UUID codelabId) {
        return new NotFoundException("Codelab with Id " + codelabId + " not found.");
    }

    public static NotFoundException courseNotFound(UUID courseId) {
        return new NotFoundException("Course with Id " + courseId + " not found.");
    }

    public static NotFoundException classGroupNotFound(UUID classGroupId) {
        return new NotFoundException("ClassGroup with Id " + classGroupId + " not found.");
    }

    public static NotFoundException postNotFound(UUID postId) {
        return new NotFoundException("Post with Id " + postId + " not found.");
    }
}
