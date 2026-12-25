package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.EmailException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

// Sends plain text only: nothing typed by a user can be read as HTML
@Service
public class EmailService implements IEmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private static final String DISABLED = "L'envoi d'emails est désactivé";

    // Absent when no mail server is configured
    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String from;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSender,
            @Value("${app.mail.enabled}") boolean enabled,
            @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    @Override
    public String getUnavailableReason() {
        return enabled && mailSender.getIfAvailable() != null ? null : DISABLED;
    }

    @Override
    public void send(String recipient, String subject, String body) {
        if (getUnavailableReason() != null) {
            throw new EmailException(DISABLED);
        }
        JavaMailSender sender = mailSender.getObject();
        InternetAddress address = parse(recipient);
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(address);
            helper.setSubject(subject);
            helper.setText(body);
            sender.send(message);
        } catch (MailException | MessagingException exception) {
            // Its message may quote the address of the customer
            logger.warn("Échec d'envoi d'email : {}", exception.getClass().getSimpleName());
            throw new EmailException("L'email n'a pas pu être envoyé, réessayez plus tard");
        }
    }

    // Exactly one address: neither a list nor an additional header
    private static InternetAddress parse(String recipient) {
        try {
            if (recipient.chars().anyMatch(Character::isISOControl)) {
                throw new AddressException();
            }
            return new InternetAddress(recipient, true);
        } catch (AddressException exception) {
            throw new BusinessRuleException("L'adresse email du destinataire est invalide");
        }
    }
}
