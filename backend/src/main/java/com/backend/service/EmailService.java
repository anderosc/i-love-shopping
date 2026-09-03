package com.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import com.backend.dto.MailBody;

@Service
public class EmailService {
    private final JavaMailSender javaMailSender;
    private final String sender;

    //responsible to sent the email
    public EmailService(
            JavaMailSender javaMailSender,
            @Value("${spring.mail.username}") String sender) {
        this.javaMailSender = javaMailSender;
        this.sender = sender;
    }

    public void sendSimpleMessage(MailBody mailBody){
        try {
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setTo(mailBody.to());
            helper.setFrom(sender);
            helper.setSubject(mailBody.subject());
            helper.setText(mailBody.text(), mailBody.html());

            javaMailSender.send(message);
        } catch (MessagingException exception) {
            throw new IllegalStateException("Could not create email", exception);
        }
    }
}
