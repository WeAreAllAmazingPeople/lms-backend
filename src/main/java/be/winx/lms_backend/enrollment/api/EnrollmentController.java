package be.winx.lms_backend.enrollment.api;

import be.winx.lms_backend.enrollment.service.EnrollmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(path = "/api")
public class EnrollmentController {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentController.class);

    private final EnrollmentService enrollmentService;
    private final EnrollmentMapper enrollmentMapper;

    public EnrollmentController(EnrollmentService enrollmentService, EnrollmentMapper enrollmentMapper) {
        this.enrollmentService = enrollmentService;
        this.enrollmentMapper = enrollmentMapper;
    }

    @PostMapping(path = "/class-groups/{classGroupId}/enrollments", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDto enrollStudentInClass(@PathVariable UUID classGroupId) {
        log.info("POST /api/class-groups/{}/enrollments called", classGroupId);

        return enrollmentMapper.toDto(enrollmentService.enroll(classGroupId));
    }
}