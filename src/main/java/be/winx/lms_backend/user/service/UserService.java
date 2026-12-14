package be.winx.lms_backend.user.service;

import be.winx.lms_backend.common.exception.BusinessException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import be.winx.lms_backend.user.service.KeycloakUserService.ProfileSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final KeycloakUserService keycloakUserService;

    public UserService(UserRepository userRepository, KeycloakUserService keycloakUserService) {
        this.userRepository = userRepository;
        this.keycloakUserService = keycloakUserService;
    }

    @Transactional
    public ProvisionResult provisionUser(UUID keycloakId, String displayName, String email, Role role) {
        log.info("provisionUser called for keycloakId={}", keycloakId);

        return userRepository.findByKeycloakId(keycloakId)
                // An existing profile is not overwritten from the token: after PUT /api/users/me the token
                // still carries the old name and email until it is refreshed.
                .map(existing -> new ProvisionResult(existing, false))
                .orElseGet(() -> {
                    User created = userRepository.save(new User(keycloakId, displayName, email, role));
                    log.info("New user {} created with role {}", created.getId(), created.getRole());
                    return new ProvisionResult(created, true);
                });
    }

    public User getUserByKeycloakId(UUID keycloakId) {
        log.info("getUserByKeycloakId called for keycloakId={}", keycloakId);

        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> NotFoundException.userNotFoundByKeycloakId(keycloakId));
    }

    /**
     * Runs outside a database transaction, so no connection is held while Keycloak is called.
     * Keycloak is the source of truth and goes first; when a later step fails, the Keycloak profile
     * is put back so both stay in sync. Our users table keeps a copy for queries such as course participants.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public User updateProfile(UUID keycloakId, String displayName, String email) {
        log.info("updateProfile called for keycloakId={}", keycloakId);

        User user = getUserByKeycloakId(keycloakId);
        String newDisplayName = displayName.trim();
        String newEmail = email.trim().toLowerCase(Locale.ROOT);
        boolean emailChange = !newEmail.equals(user.getEmail());
        boolean profileChange = emailChange || !newDisplayName.equals(user.getDisplayName());

        if (emailChange && userRepository.existsByEmailAndKeycloakIdNot(newEmail, keycloakId)) {
            throw new BusinessException("email", "email already exists", HttpStatus.CONFLICT);
        }

        ProfileSnapshot previous = profileChange
                ? keycloakUserService.updateProfile(keycloakId, newDisplayName, newEmail)
                : null;

        user.updateProfile(newDisplayName, newEmail);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataAccessException e) {
            log.error("Saving user {} (keycloakId={}) in the database failed after the Keycloak update.",
                    user.getId(), keycloakId, e);
            restoreKeycloakProfile(keycloakId, previous, e);
            if (e instanceof DataIntegrityViolationException) {
                throw new BusinessException("email", "email already exists", HttpStatus.CONFLICT);
            }
            throw e;
        }
    }

    private void restoreKeycloakProfile(UUID keycloakId, ProfileSnapshot previous, RuntimeException cause) {
        if (previous == null) {
            return;
        }
        try {
            keycloakUserService.restoreProfile(keycloakId, previous);
        } catch (RuntimeException restoreFailure) {
            log.error("Restoring the Keycloak profile of keycloakId={} failed. "
                    + "Keycloak and the database are now out of sync.", keycloakId, restoreFailure);
            cause.addSuppressed(restoreFailure);
        }
    }

    public User getUserById(UUID userId) {
        log.info("getUserById called for userId={}", userId);

        return userRepository.findById(userId)
                .orElseThrow(() -> NotFoundException.userNotFoundById(userId));
    }
}
