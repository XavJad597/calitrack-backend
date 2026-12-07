package com.calitrack.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.calitrack.common.AppProperties;

/** SMTP delivery (Mailpit locally, a real provider in the demo). Failures are logged, never thrown. */
@Component
public class MailResetCodeMailer implements ResetCodeMailer {

    private static final Logger log = LoggerFactory.getLogger(MailResetCodeMailer.class);

    private final JavaMailSender mailSender;
    private final AppProperties props;

    public MailResetCodeMailer(JavaMailSender mailSender, AppProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    @Override
    public void send(String email, String code, int validMinutes) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.mailFrom());
        message.setTo(email);
        message.setSubject("Your CaliTrack reset code");
        message.setText("Your CaliTrack code is " + code + ".\n\nIt is valid for " + validMinutes
                + " minutes. If you did not ask for it, you can ignore this email.");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            // Do not reveal (through an error response) whether the email exists or whether mail works.
            log.warn("Could not send reset code email: {}", e.getMessage());
        }
    }
}
