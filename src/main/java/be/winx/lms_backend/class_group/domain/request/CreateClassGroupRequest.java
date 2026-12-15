package be.winx.lms_backend.class_group.domain.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateClassGroupRequest(
        @NotNull(message = "Name is a required field.")
        @Pattern(regexp = "^[A-Z]+_[0-9]{4}_(0[1-9]|1[0-2])$",
                message = "Name must follow the format <TOPIC>_YYYY_MM with uppercase letters, a 4-digit year, and a valid month (01-12).")
        @Size(max = 255, message = "Name can only be 255 characters at maximum.")
        String name,

        // Optional
        UUID courseId
) {

        public CreateClassGroupRequest(String name) {
                this(name, null);
        }
}
