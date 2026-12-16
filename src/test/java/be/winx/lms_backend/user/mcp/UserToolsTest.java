package be.winx.lms_backend.user.mcp;

import be.winx.lms_backend.user.api.UserMapper;
import be.winx.lms_backend.user.api.dto.UserDto;
import be.winx.lms_backend.user.domain.Role;
import be.winx.lms_backend.user.domain.User;
import be.winx.lms_backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * The user tools only pass the arguments on to {@link UserService} and map the result.
 * Who may do what and which arguments are valid is tested in UserServiceGuardsTest and UserServiceTest.
 */
@ExtendWith(MockitoExtension.class)
class UserToolsTest {

    @Mock
    private UserService userService;

    private UserTools userTools;

    @BeforeEach
    void setUp() {
        userTools = new UserTools(userService, new UserMapper());
    }

    @Test
    void getMyProfile_returnsTheCaller() {
        when(userService.getCurrentUser())
                .thenReturn(new User(UUID.randomUUID(), "Student", "student@test.test", Role.STUDENT));

        UserDto profile = userTools.getMyProfile();

        assertThat(profile.displayName()).isEqualTo("Student");
        assertThat(profile.email()).isEqualTo("student@test.test");
        assertThat(profile.role()).isEqualTo(Role.STUDENT);
    }

    @Test
    void updateMyProfile_updatesTheCallersProfile() {
        when(userService.updateCurrentUserProfile("New Name", "new@test.test"))
                .thenReturn(new User(UUID.randomUUID(), "New Name", "new@test.test", Role.STUDENT));

        UserDto profile = userTools.updateMyProfile("New Name", "new@test.test");

        assertThat(profile.displayName()).isEqualTo("New Name");
        assertThat(profile.email()).isEqualTo("new@test.test");
    }

    @Test
    void getUser_returnsTheUser() {
        UUID userId = UUID.randomUUID();
        when(userService.getUserById(userId))
                .thenReturn(new User(UUID.randomUUID(), "Coach", "coach@test.test", Role.COACH));

        UserDto user = userTools.getUser(userId);

        assertThat(user.displayName()).isEqualTo("Coach");
    }
}
