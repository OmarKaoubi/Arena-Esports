package com.esport.coaching.notification;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    private final JavaMailSender sender = mock(JavaMailSender.class);

    @Test
    @DisplayName("sans MAIL_USERNAME, ou sans adresse dans le jeton : aucun envoi")
    void nothingIsSentWithoutConfiguration() {
        new EmailService(sender, "", "").send("yacine@example.com", "Sujet", "Texte");
        new EmailService(sender, "nexusplay@example.com", "").send(null, "Sujet", "Texte");
        verifyNoInteractions(sender);
    }

    @Test
    @DisplayName("paiement confirmé : le message contient la séance, le prix et la date")
    void confirmationMessage() {
        new PaymentNotificationListener(new EmailService(sender, "nexusplay@example.com", "")).onPaymentConfirmed(new PaymentConfirmedEvent(
                9L, "yacine@example.com", "player", "Aim", new BigDecimal("30.00"), LocalDateTime.of(2027, 1, 5, 18, 0)));

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly("yacine@example.com");
        assertThat(mail.getValue().getText()).contains("Bonjour player", "30.00 €", "Aim", "05/01/2027 à 18:00", "n°9");
    }

    @Test
    @DisplayName("serveur de messagerie injoignable : le paiement n'échoue pas")
    void failureIsSwallowed() {
        doThrow(new MailSendException("injoignable")).when(sender).send(any(SimpleMailMessage.class));
        assertThatCode(() -> new EmailService(sender, "nexusplay@example.com", "").send("yacine@example.com", "Sujet", "Texte")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("MAIL_TO réglé : la confirmation va à cette adresse, même si le compte n'a pas d'e-mail")
    void everythingGoesToTheChosenAddress() {
        EmailService service = new EmailService(sender, "nexusplay@example.com", " equipe@example.com ");
        service.send("yacine@example.com", "Sujet", "Texte");
        service.send(null, "Sujet", "Texte");
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, times(2)).send(mail.capture());
        assertThat(mail.getAllValues()).allSatisfy(m -> assertThat(m.getTo()).containsExactly("equipe@example.com"));
    }
}
