package com.wiremit.forexrateaggregator.service;

import com.wiremit.forexrateaggregator.dto.ForgotPasswordRequest;
import com.wiremit.forexrateaggregator.dto.JwtResponse;
import com.wiremit.forexrateaggregator.dto.LoginRequest;
import com.wiremit.forexrateaggregator.dto.ResetPasswordRequest;
import com.wiremit.forexrateaggregator.dto.SignupRequest;
import com.wiremit.forexrateaggregator.entity.User;
import com.wiremit.forexrateaggregator.exception.UserAlreadyExistsException;
import com.wiremit.forexrateaggregator.repository.UserRepository;
import com.wiremit.forexrateaggregator.security.JwtUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private EmailService emailService;

    @Value("${app.email.verification.token-expiry-hours}")
    private int verificationTokenExpiryHours;

    public JwtResponse authenticateUser(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String jwt = jwtUtils.generateJwtToken(userDetails);

        User user = (User) userDetails;
        if (!user.isEmailVerified()) {
            throw new IllegalArgumentException("Please verify your email before logging in. Check your inbox for verification link.");
        }
        
        return new JwtResponse(jwt, user.getUsername(), user.getEmail());
    }

    public void registerUser(SignupRequest signUpRequest) {
        if (userRepository.existsByUsername(signUpRequest.getUsername())) {
            throw new UserAlreadyExistsException("Error: Username is already taken!");
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            throw new UserAlreadyExistsException("Error: Email is already in use!");
        }
        User user = new User(signUpRequest.getUsername(),
                signUpRequest.getEmail(),
                encoder.encode(signUpRequest.getPassword()));
        String verificationToken = UUID.randomUUID().toString();
        user.setEmailVerificationToken(verificationToken);
        user.setEmailVerificationExpiresAt(LocalDateTime.now().plusHours(verificationTokenExpiryHours));
        user.setEmailVerified(false);

        userRepository.save(user);
        logger.info("User registered successfully: {}", user.getUsername());
        try {
            emailService.sendEmailVerification(user.getEmail(), user.getUsername(), verificationToken);
            logger.info("Verification email sent to: {}", user.getEmail());
        } catch (Exception e) {
            logger.error("Failed to send verification email to: {}", user.getEmail(), e);
        }
    }

    public void verifyEmail(String token) {
        Optional<User> userOpt = userRepository.findByEmailVerificationToken(token);
        
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid verification token");
        }

        User user = userOpt.get();
        
        if (user.getEmailVerificationExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Verification token has expired");
        }

        if (user.isEmailVerified()) {
            throw new IllegalArgumentException("Email is already verified");
        }
        user.setEmailVerified(true);
        user.setEmailVerificationToken(null);
        user.setEmailVerificationExpiresAt(null);
        
        userRepository.save(user);
        logger.info("Email verified successfully for user: {}", user.getUsername());
        try {
            emailService.sendWelcomeEmail(user.getEmail(), user.getUsername());
        } catch (Exception e) {
            logger.error("Failed to send welcome email to: {}", user.getEmail(), e);
        }
    }
    public void resendVerificationEmail(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }
        User user = userOpt.get();
        if (user.isEmailVerified()) {
            throw new IllegalArgumentException("Email is already verified");
        }
        String verificationToken = UUID.randomUUID().toString();
        user.setEmailVerificationToken(verificationToken);
        user.setEmailVerificationExpiresAt(LocalDateTime.now().plusHours(verificationTokenExpiryHours));
        userRepository.save(user);
        try {
            emailService.sendEmailVerification(user.getEmail(), user.getUsername(), verificationToken);
            logger.info("Verification email resent to: {}", user.getEmail());
        } catch (Exception e) {
            logger.error("Failed to resend verification email to: {}", user.getEmail(), e);
            throw new RuntimeException("Failed to send verification email");
        }
    }
}