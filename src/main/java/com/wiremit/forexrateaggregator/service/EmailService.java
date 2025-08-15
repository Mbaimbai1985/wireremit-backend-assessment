package com.wiremit.forexrateaggregator.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    @Value("${app.email.from}")
    private String fromEmail;
    public void sendTemplatedEmail(String to, String subject, String template, Map<String, Object> variables) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            Context context = new Context();
            context.setVariables(variables);
            String htmlContent = templateEngine.process(template, context);
            helper.setText(htmlContent, true);
            mailSender.send(message);
            logger.info("Email sent successfully to: {}", to);

        } catch (MessagingException e) {
            logger.error("Failed to send email to: {}", to, e);
            throw new RuntimeException("Failed to send email", e);
        }
    }
    public void sendEmailVerification(String to, String username, String verificationToken) {
        String verificationUrl = buildVerificationUrl(verificationToken);
        
        Map<String, Object> variables = Map.of(
                "username", username,
                "verificationUrl", verificationUrl
        );

        sendTemplatedEmail(
                to,
                "Verify Your Email - Wiremit",
                "email-verification",
                variables
        );
    }
    public void sendWelcomeEmail(String to, String username) {
        Map<String, Object> variables = Map.of(
                "username", username
        );

        String welcomeContent = String.format(
                "Hello %s,\n\n" +
                "Welcome to Wiremit Forex Rate Aggregator! Your email has been successfully verified.\n\n" +
                "You can now access our comprehensive forex rates and start using our services.\n\n" +
                "Best regards,\nThe Wiremit Team",
                username
        );

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject("Welcome to Wiremit!");
            helper.setText(welcomeContent, false);

            mailSender.send(message);
            logger.info("Welcome email sent to: {}", to);

        } catch (MessagingException e) {
            logger.error("Failed to send welcome email to: {}", to, e);
        }
    }

    @Value("${app.email.verification.url}")
    private String verificationBaseUrl;

   /* @Value("${app.email.password-reset.url}")
    private String passwordResetBaseUrl;*/

    private String buildVerificationUrl(String token) {
        return verificationBaseUrl + "?token=" + token;
    }

/*    private String buildPasswordResetUrl(String token) {
        return passwordResetBaseUrl + "?token=" + token;
    }*/
}