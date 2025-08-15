package com.wiremit.forexrateaggregator;

import com.wiremit.forexrateaggregator.dto.ExternalApiRate;
import com.wiremit.forexrateaggregator.dto.ForgotPasswordRequest;
import com.wiremit.forexrateaggregator.dto.LoginRequest;
import com.wiremit.forexrateaggregator.dto.ResetPasswordRequest;
import com.wiremit.forexrateaggregator.dto.SignupRequest;
import com.wiremit.forexrateaggregator.entity.ForexRate;
import com.wiremit.forexrateaggregator.entity.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TestDataFactory {
    
    private static final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    
    public static User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("davymbaimbai@gmail.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setRole(User.Role.USER);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return user;
    }
    
    public static User createTestAdmin() {
        User user = new User();
        user.setId(2L);
        user.setUsername("admin");
        user.setEmail("admin@example.com");
        user.setPassword(passwordEncoder.encode("admin123"));
        user.setRole(User.Role.ADMIN);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return user;
    }
    
    public static SignupRequest createSignupRequest() {
        return new SignupRequest("newuser", "new@example.com", "newpassword123");
    }
    
    public static ForgotPasswordRequest createForgotPasswordRequest() {
        return new ForgotPasswordRequest("davymbaimbai@gmail.com");
    }
    
    public static ResetPasswordRequest createResetPasswordRequest() {
        return new ResetPasswordRequest("test-token", "newpassword123", "newpassword123");
    }
    
    public static LoginRequest createLoginRequest() {
        return new LoginRequest("testuser", "password123");
    }
    
    public static ForexRate createTestForexRate(String currencyPair) {
        ForexRate rate = new ForexRate();
        rate.setId(1L);
        rate.setCurrencyPair(currencyPair);
        rate.setRate(new BigDecimal("1.250000"));
        rate.setAverageRate(new BigDecimal("1.136364"));
        rate.setMarkupRate(new BigDecimal("1.250000"));
        rate.setTimestamp(LocalDateTime.now());
        rate.setSourceRates("{\"ExchangeRate-API\":{\"rate\":1.25,\"success\":true,\"timestamp\":\"" + LocalDateTime.now() + "\"}}");
        return rate;
    }
    
    public static ExternalApiRate createSuccessfulApiRate(String source, String currencyPair) {
        return new ExternalApiRate(source, currencyPair, new BigDecimal("1.25"));
    }
    
    public static ExternalApiRate createFailedApiRate(String source, String currencyPair) {
        return new ExternalApiRate(source, currencyPair, "API error");
    }
}