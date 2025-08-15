package com.wiremit.forexrateaggregator.service;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private TemplateEngine templateEngine;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromEmail", "davidm.mbaimbai@gmail.com");
        ReflectionTestUtils.setField(emailService, "verificationBaseUrl", "http://localhost:8080/api/auth/verify-email");
    }

    @Test
    void sendEmailVerification_Success() {
        String to = "davymbaimbai@gmail.com";
        String username = "testuser";
        String verificationToken = "test-token";
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email-verification"), any())).thenReturn("<html>Verification Email</html>");
        emailService.sendEmailVerification(to, username, verificationToken);
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
        verify(templateEngine).process(eq("email-verification"), any());
    }

    @Test
    void sendWelcomeEmail_Success() {
        String to = "davymbaimbai@gmail.com";
        String username = "testuser";
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendWelcomeEmail(to, username);
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void sendTemplatedEmail_Success() {
        String to = "davymbaimbai@gmail.com";
        String subject = "Test Subject";
        String template = "test-template";
        Map<String, Object> variables = Map.of("username", "testuser");
        
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq(template), any())).thenReturn("<html>Test Content</html>");
        emailService.sendTemplatedEmail(to, subject, template, variables);
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
        verify(templateEngine).process(eq(template), any());
    }

    @Test
    void sendTemplatedEmail_MailException() {
        String to = "davymbaimbai@gmail.com";
        String subject = "Test Subject";
        String template = "test-template";
        Map<String, Object> variables = Map.of("username", "testuser");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq(template), any())).thenReturn("<html>Test Content</html>");
        doThrow(new RuntimeException("Mail server error")).when(mailSender).send(mimeMessage);
        assertThrows(RuntimeException.class, () -> 
            emailService.sendTemplatedEmail(to, subject, template, variables));
    }
}