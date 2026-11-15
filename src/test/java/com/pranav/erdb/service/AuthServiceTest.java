package com.pranav.erdb.service;

import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.dto.auth.JwtTokenPair;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.UserPassword;
import com.pranav.erdb.errors.UnauthorizedException;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.repositories.UserRepository;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.auth.UserEmailPasswordLoginDataValidator;
import com.pranav.erdb.validator.auth.UserEmailPasswordSignupDataValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final String VALID_PASSWORD = "Secret@1";

    @Mock
    private DataValidatorFactory dataValidatorFactory;
    @Spy
    private BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder(4);
    @Mock
    private UserService userService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TokenService tokenService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(dataValidatorFactory.getDataValidator(EmailPasswordSignUpDTO.class))
                .thenReturn(new UserEmailPasswordSignupDataValidator());
        when(dataValidatorFactory.getDataValidator(EmailPasswordLoginDTO.class))
                .thenReturn(new UserEmailPasswordLoginDataValidator());
    }

    @Test
    void signUp_savesUserWithNormalizedEmailNameAndHashedPassword() throws ValidationException {
        authService.signUpEmailPassword(new EmailPasswordSignUpDTO("  John Doe ", " John@Example.com ", VALID_PASSWORD));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).createUser(captor.capture());
        User saved = captor.getValue();
        assertEquals("john@example.com", saved.getEmail());
        assertEquals("John Doe", saved.getName());
        assertTrue(bCryptPasswordEncoder.matches(VALID_PASSWORD, saved.getUserPassword().getPasswordHash()));
        assertSame(saved, saved.getUserPassword().getUser());
    }

    @Test
    void signUp_rejectsInvalidEmail() {
        ValidationException e = assertThrows(ValidationException.class, () ->
                authService.signUpEmailPassword(new EmailPasswordSignUpDTO("John Doe", "not-an-email", VALID_PASSWORD)));
        assertEquals("Validation Error while signup", e.getMessage());
        verify(userService, never()).createUser(any());
    }

    @Test
    void signUp_rejectsWeakPassword() {
        assertThrows(ValidationException.class, () ->
                authService.signUpEmailPassword(new EmailPasswordSignUpDTO("John Doe", "john@example.com", "password")));
        verify(userService, never()).createUser(any());
    }

    @Test
    void signUp_rejectsShortName() {
        assertThrows(ValidationException.class, () ->
                authService.signUpEmailPassword(new EmailPasswordSignUpDTO("Jo", "john@example.com", VALID_PASSWORD)));
        verify(userService, never()).createUser(any());
    }

    @Test
    void signUp_rejectsDuplicateEmail() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () ->
                authService.signUpEmailPassword(new EmailPasswordSignUpDTO("John Doe", "John@example.com", VALID_PASSWORD)));
        assertEquals("Email already registered", e.getMessage());
        verify(userService, never()).createUser(any());
    }

    @Test
    void login_returnsTokensForValidCredentialsWithMixedCaseEmail() throws ValidationException {
        User user = activeUser(User.Status.ACTIVE);
        JwtTokenPair pair = new JwtTokenPair("access", "refresh");
        when(userRepository.getUserByEmail("john@example.com")).thenReturn(user);
        when(tokenService.generateJwtPair(user)).thenReturn(pair);

        assertSame(pair, authService.loginEmailPassword(new EmailPasswordLoginDTO("John@Example.com", VALID_PASSWORD)));
    }

    @Test
    void login_rejectsUnknownUserWithGenericMessage() {
        UnauthorizedException e = assertThrows(UnauthorizedException.class, () ->
                authService.loginEmailPassword(new EmailPasswordLoginDTO("nobody@example.com", VALID_PASSWORD)));
        assertEquals("Invalid email or password", e.getMessage());
    }

    @Test
    void login_rejectsWrongPasswordWithGenericMessage() {
        User user = activeUser(User.Status.ACTIVE);
        when(userRepository.getUserByEmail("john@example.com")).thenReturn(user);

        UnauthorizedException e = assertThrows(UnauthorizedException.class, () ->
                authService.loginEmailPassword(new EmailPasswordLoginDTO("john@example.com", "Wrong@123")));
        assertEquals("Invalid email or password", e.getMessage());
        verify(tokenService, never()).generateJwtPair(any());
    }

    @Test
    void login_rejectsInactiveUser() {
        User user = activeUser(User.Status.INACTIVE);
        when(userRepository.getUserByEmail("john@example.com")).thenReturn(user);

        assertThrows(UnauthorizedException.class, () ->
                authService.loginEmailPassword(new EmailPasswordLoginDTO("john@example.com", VALID_PASSWORD)));
    }

    @Test
    void login_rejectsInvalidEmailFormat() {
        assertThrows(ValidationException.class, () ->
                authService.loginEmailPassword(new EmailPasswordLoginDTO("bad-email", VALID_PASSWORD)));
    }

    private User activeUser(User.Status status) {
        User user = User.builder().email("john@example.com").name("John Doe").status(status).build();
        user.setUserPassword(UserPassword.builder().passwordHash(bCryptPasswordEncoder.encode(VALID_PASSWORD)).build());
        return user;
    }
}
