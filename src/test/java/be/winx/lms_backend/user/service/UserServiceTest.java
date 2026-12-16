package be.winx.lms_backend.user.service;

import be.winx.lms_backend.common.exception.BusinessException;
import be.winx.lms_backend.common.exception.NotFoundException;
import be.winx.lms_backend.common.security.CurrentUser;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.repository.UserRepository;
import be.winx.lms_backend.user.service.KeycloakUserService.ProfileSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private KeycloakUserService keycloakUserService;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private TokenClaims tokenClaims;

    @InjectMocks
    private UserService userService;

    /** The Keycloak id of the caller: services never take it as a parameter, they ask {@link CurrentUser}. */
    private final UUID keycloakId = UUID.randomUUID();

    @BeforeEach
    void authenticateCaller() {
        lenient().when(currentUser.keycloakId()).thenReturn(keycloakId);
    }

    private void tokenHasClaims(String displayName, String email, Role role) {
        when(tokenClaims.displayName()).thenReturn(displayName);
        when(tokenClaims.email()).thenReturn(email);
        when(tokenClaims.role()).thenReturn(role);
    }

    @Test
    void provisionCurrentUser_whenUserAlreadyExists_returnsItWithoutOverwritingFromToken() {
        User existing = new User(keycloakId, "Current name", "current@example.com", Role.STUDENT);
        tokenHasClaims("Stale name", "stale@example.com", Role.STUDENT);
        when(userRepository.findByKeycloakId(keycloakId)).thenReturn(Optional.of(existing));

        ProvisionResult result = userService.provisionCurrentUser();

        assertThat(result.created()).isFalse();
        assertThat(result.user()).isSameAs(existing);
        assertThat(existing.getDisplayName()).isEqualTo("Current name");
        assertThat(existing.getEmail()).isEqualTo("current@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void provisionCurrentUser_whenUserDoesNotExist_createsNewUserFromTokenClaims() {
        User existing = new User(keycloakId, "New name", "new@example.com", Role.STUDENT);
        tokenHasClaims("New name", "new@example.com", Role.STUDENT);
        when(userRepository.findByKeycloakId(keycloakId)).thenReturn(Optional.empty());
        when(userRepository.save(any())).thenReturn(existing);

        ProvisionResult result = userService.provisionCurrentUser();

        assertThat(result.created()).isTrue();
        assertThat(result.user()).isSameAs(existing);
        assertThat(existing.getDisplayName()).isEqualTo("New name");
        assertThat(existing.getEmail()).isEqualTo("new@example.com");
        verify(userRepository).save(any());
    }

    @Test
    void getCurrentUser_whenUserAlreadyExists_returnsUser() {
        User existing = new User(keycloakId, "New name", "new@example.com", Role.STUDENT);
        when(userRepository.findByKeycloakId(keycloakId)).thenReturn(Optional.of(existing));

        User foundUser = userService.getCurrentUser();

        assertThat(foundUser)
                .usingRecursiveComparison()
                .isEqualTo(existing);
    }

    @Test
    void getCurrentUser_whenUserDoesNotExist_throwNotFoundException() {
        when(userRepository.findByKeycloakId(keycloakId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getCurrentUser())
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User with keycloakId " + keycloakId + " not found.");
    }

    private User existingUser(UUID keycloakId) {
        User user = new User(keycloakId, "Ada", "ada@example.com", Role.STUDENT);
        when(userRepository.findByKeycloakId(keycloakId)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void updateCurrentUserProfile_newDisplayNameAndEmail_trimsAndNormalizes_updatesKeycloakThenDatabase() {
        User user = existingUser(keycloakId);
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        User result = userService.updateCurrentUserProfile(" Ada Lovelace ", " New@Example.com ");

        InOrder inOrder = inOrder(keycloakUserService, userRepository);
        inOrder.verify(keycloakUserService).updateProfile(keycloakId, "Ada Lovelace", "new@example.com");
        inOrder.verify(userRepository).saveAndFlush(user);
        assertThat(result.getDisplayName()).isEqualTo("Ada Lovelace");
        assertThat(result.getEmail()).isEqualTo("new@example.com");
    }

    @Test
    void updateCurrentUserProfile_nothingChanged_doesNotCallKeycloak() {
        User user = existingUser(keycloakId);
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        userService.updateCurrentUserProfile("Ada", "ada@example.com");

        verifyNoInteractions(keycloakUserService);
        verify(userRepository).saveAndFlush(user);
    }

    @Test
    void updateCurrentUserProfile_emailTakenInDatabase_throwsConflictBeforeCallingKeycloak() {
        existingUser(keycloakId);
        when(userRepository.existsByEmailAndKeycloakIdNot("taken@example.com", keycloakId)).thenReturn(true);

        assertThatThrownBy(() -> userService.updateCurrentUserProfile("Ada", "taken@example.com"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("email already exists")
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);

        verifyNoInteractions(keycloakUserService);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCurrentUserProfile_emailAlreadyExistsInKeycloak_doesNotTouchDatabase() {
        User user = existingUser(keycloakId);
        doThrow(new BusinessException("email", "email already exists", HttpStatus.CONFLICT))
                .when(keycloakUserService).updateProfile(keycloakId, "Other", "taken@example.com");

        assertThatThrownBy(() -> userService.updateCurrentUserProfile("Other", "taken@example.com"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("email already exists");

        assertThat(user.getEmail()).isEqualTo("ada@example.com");
        assertThat(user.getDisplayName()).isEqualTo("Ada");
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateCurrentUserProfile_emailConflictInDatabaseAfterKeycloakUpdate_restoresKeycloakAndThrowsConflict() {
        User user = existingUser(keycloakId);
        ProfileSnapshot previous = new ProfileSnapshot("Ada", "ada@example.com", true);
        when(keycloakUserService.updateProfile(keycloakId, "Ada", "new@example.com")).thenReturn(previous);
        when(userRepository.saveAndFlush(user)).thenThrow(new DataIntegrityViolationException("duplicate email"));

        assertThatThrownBy(() -> userService.updateCurrentUserProfile("Ada", "new@example.com"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("email already exists")
                .extracting("status").isEqualTo(HttpStatus.CONFLICT);

        verify(keycloakUserService).restoreProfile(keycloakId, previous);
    }

    @Test
    void updateCurrentUserProfile_databaseUnavailableAfterKeycloakUpdate_restoresKeycloakAndRethrows() {
        User user = existingUser(keycloakId);
        ProfileSnapshot previous = new ProfileSnapshot("Ada", "ada@example.com", true);
        when(keycloakUserService.updateProfile(keycloakId, "Bloom", "ada@example.com")).thenReturn(previous);
        when(userRepository.saveAndFlush(user)).thenThrow(new QueryTimeoutException("db down"));

        assertThatThrownBy(() -> userService.updateCurrentUserProfile("Bloom", "ada@example.com"))
                .isInstanceOf(QueryTimeoutException.class);

        verify(keycloakUserService).restoreProfile(keycloakId, previous);
    }

    @Test
    void updateCurrentUserProfile_restoreFails_keepsOriginalErrorWithRestoreFailureSuppressed() {
        User user = existingUser(keycloakId);
        ProfileSnapshot previous = new ProfileSnapshot("Ada", "ada@example.com", true);
        when(keycloakUserService.updateProfile(keycloakId, "Bloom", "ada@example.com")).thenReturn(previous);
        QueryTimeoutException dbFailure = new QueryTimeoutException("db down");
        when(userRepository.saveAndFlush(user)).thenThrow(dbFailure);
        IllegalStateException restoreFailure = new IllegalStateException("Keycloak down");
        doThrow(restoreFailure).when(keycloakUserService).restoreProfile(keycloakId, previous);

        assertThatThrownBy(() -> userService.updateCurrentUserProfile("Bloom", "ada@example.com"))
                .isSameAs(dbFailure)
                .hasSuppressedException(restoreFailure);
    }

    @Test
    void updateCurrentUserProfile_userNotFound_throwsNotFoundException() {
        when(userRepository.findByKeycloakId(keycloakId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateCurrentUserProfile("Ada", "ada@example.com"))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(keycloakUserService);
    }

    @Test
    void getUser_whenUserDoesNotExist_throwsNotFoundException() {
        UUID nonExistingUserId = UUID.randomUUID();
        when(userRepository.findById(eq(nonExistingUserId))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(nonExistingUserId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("User with id " + nonExistingUserId + " not found.");
    }
}
