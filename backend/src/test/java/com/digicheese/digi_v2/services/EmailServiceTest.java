package com.digicheese.digi_v2.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.exceptions.EmailException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private ObjectProvider<JavaMailSender> provider;

    @Mock
    private JavaMailSender mailSender;

    @Test
    void sendsNothingWhenDisabledEvenWithAMailServer() {
        EmailService emailService = new EmailService(provider, false, "from@example.com");

        assertThat(emailService.getUnavailableReason()).isEqualTo("L'envoi d'emails est désactivé");
        assertThatThrownBy(() -> emailService.send("to@example.com", "Sujet", "Texte"))
                .isInstanceOf(EmailException.class);
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void isUnavailableWithoutAnyMailServer() {
        when(provider.getIfAvailable()).thenReturn(null);

        assertThat(new EmailService(provider, true, "from@example.com").getUnavailableReason())
                .isEqualTo("L'envoi d'emails est désactivé");
    }
}
