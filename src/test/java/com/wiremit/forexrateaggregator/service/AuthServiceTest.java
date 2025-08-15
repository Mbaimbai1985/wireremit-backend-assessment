package com.wiremit.forexrateaggregator.service;

import com.wiremit.forexrateaggregator.TestDataFactory;
import com.wiremit.forexrateaggregator.dto.ForgotPasswordRequest;
import com.wiremit.forexrateaggregator.dto.JwtResponse;
import com.wiremit.forexrateaggregator.dto.LoginRequest;
import com.wiremit.forexrateaggregator.dto.ResetPasswordRequest;
import com.wiremit.forexrateaggregator.dto.SignupRequest;
import com.wiremit.forexrateaggregator.entity.User;
import com.wiremit.forexrateaggregator.exception.UserAlreadyExistsException;
import com.wiremit.forexrateaggregator.repository.UserRepository;
import com.wiremit.forexrateaggregator.security.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtils jwtUtils;

    @Mock
    private EmailService emailService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthService authService;

    private User testUser;
    private LoginRequest loginRequest;
    private SignupRequest signupRequest;

    @BeforeEach
    void setUp() {
        testUser = TestDataFactory.createTestUser();
        loginRequest = TestDataFactory.createLoginRequest();
        signupRequest = TestDataFactory.createSignupRequest();
        ReflectionTestUtils.setField(authService, "verificationTokenExpiryHours", 24);
    }

    @Test
    void authenticateUser_Success() {
        testUser.setEmailVerified(true);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(testUser);
        when(jwtUtils.generateJwtToken(any())).thenReturn("test-jwt-token");

        JwtResponse result = authService.authenticateUser(loginRequest);

        assertNotNull(result);
        assertEquals("test-jwt-token", result.getToken());
        assertEquals("testuser", result.getUsername());
        assertEquals("davymbaimbai@gmail.com", result.getEmail());
        assertEquals("Bearer", result.getType());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtUtils).generateJwtToken(any());
    }


    @Test
    void authenticateUser_BadCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));
        assertThrows(BadCredentialsException.class, () -> authService.authenticateUser(loginRequest));
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verifyNoInteractions(jwtUtils);
    }

    @Test
    void registerUser_Success() {
        when(userRepository.existsByUsername(signupRequest.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(signupRequest.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(signupRequest.getPassword())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        authService.registerUser(signupRequest);
        verify(userRepository).existsByUsername(signupRequest.getUsername());
        verify(userRepository).existsByEmail(signupRequest.getEmail());
        verify(passwordEncoder).encode(signupRequest.getPassword());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_UsernameAlreadyExists() {
        when(userRepository.existsByUsername(signupRequest.getUsername())).thenReturn(true);
        UserAlreadyExistsException exception = assertThrows(UserAlreadyExistsException.class,
                () -> authService.registerUser(signupRequest));

        assertEquals("Error: Username is already taken!", exception.getMessage());

        verify(userRepository).existsByUsername(signupRequest.getUsername());
        verify(userRepository, never()).existsByEmail(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_EmailAlreadyExists() {
        when(userRepository.existsByUsername(signupRequest.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(signupRequest.getEmail())).thenReturn(true);
        UserAlreadyExistsException exception = assertThrows(UserAlreadyExistsException.class,
                () -> authService.registerUser(signupRequest));

        assertEquals("Error: Email is already in use!", exception.getMessage());

        verify(userRepository).existsByUsername(signupRequest.getUsername());
        verify(userRepository).existsByEmail(signupRequest.getEmail());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyEmail_Success() {
        String token = "valid-token";
        testUser.setEmailVerificationToken(token);
        testUser.setEmailVerificationExpiresAt(LocalDateTime.now().plusHours(1));
        testUser.setEmailVerified(false);
        when(userRepository.findByEmailVerificationToken(token)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        authService.verifyEmail(token);
        assertTrue(testUser.isEmailVerified());
        assertNull(testUser.getEmailVerificationToken());
        assertNull(testUser.getEmailVerificationExpiresAt());
        
        verify(userRepository).findByEmailVerificationToken(token);
        verify(userRepository).save(testUser);
        verify(emailService).sendWelcomeEmail(testUser.getEmail(), testUser.getUsername());
    }

    @Test
    void verifyEmail_InvalidToken() {
        String token = "invalid-token";
        when(userRepository.findByEmailVerificationToken(token)).thenReturn(Optional.empty());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail(token));

        assertEquals("Invalid verification token", exception.getMessage());
        verify(userRepository).findByEmailVerificationToken(token);
        verifyNoInteractions(emailService);
    }

    @Test
    void verifyEmail_ExpiredToken() {
        String token = "expired-token";
        testUser.setEmailVerificationToken(token);
        testUser.setEmailVerificationExpiresAt(LocalDateTime.now().minusHours(1));
        
        when(userRepository.findByEmailVerificationToken(token)).thenReturn(Optional.of(testUser));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> authService.verifyEmail(token));

        assertEquals("Verification token has expired", exception.getMessage());
    }



    @Test
    void resendVerificationEmail_Success() {
        String email = "davymbaimbai@gmail.com";
        testUser.setEmailVerified(false);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        authService.resendVerificationEmail(email);
        assertNotNull(testUser.getEmailVerificationToken());
        assertNotNull(testUser.getEmailVerificationExpiresAt());
        
        verify(userRepository).findByEmail(email);
        verify(userRepository).save(testUser);
        verify(emailService).sendEmailVerification(eq(testUser.getEmail()), eq(testUser.getUsername()), anyString());
    }

    @Test
    void resendVerificationEmail_UserNotFound() {
        String email = "nonexistent@example.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> authService.resendVerificationEmail(email));

        assertEquals("User not found", exception.getMessage());
    }

    @Test
    void resendVerificationEmail_AlreadyVerified() {
        String email = "davymbaimbai@gmail.com";
        testUser.setEmailVerified(true);
        
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(testUser));
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> authService.resendVerificationEmail(email));

        assertEquals("Email is already verified", exception.getMessage());
    }
}