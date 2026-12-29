package com.esport.coaching.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** Envoi d'e-mails via Gmail (SMTP). Ne lève jamais d'exception : un e-mail raté ne casse pas le paiement. */
@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String from;
    private final String onlyTo;

    public EmailService(JavaMailSender mailSender, @Value("${spring.mail.username:}") String from,
                        @Value("${notification.mail-to:}") String onlyTo) {
        this.mailSender = mailSender;
        this.from = from;
        this.onlyTo = onlyTo.trim();
        if (from.isBlank()) log.warn("⚠️ MAIL_USERNAME non défini : les e-mails ne seront pas envoyés");
    }

    public void send(String to, String subject, String text) {
        if (from.isBlank()) { log.info("E-mail ignoré (MAIL_* non configuré) → {}", subject); return; }
        // MAIL_TO : toutes les confirmations vont à cette adresse (les comptes de démonstration n'ont pas de vraie boîte)
        if (!onlyTo.isEmpty()) to = onlyTo;
        if (to == null || to.isBlank()) { log.info("E-mail ignoré : aucun e-mail dans le jeton du joueur"); return; }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(text);
            mailSender.send(msg);
            log.info("📧 E-mail de confirmation envoyé à {}", mask(to));
        } catch (Exception e) {
            log.error("📧 Échec de l'envoi de l'e-mail à {} : {}", mask(to), e.getMessage());
        }
    }

    /** yosr.laouini@gmail.com → yo****@gmail.com (pas d'adresse complète dans les logs). */
    private String mask(String email) {
        int at = email.indexOf('@');
        return at <= 2 ? "****" + email.substring(Math.max(at, 0)) : email.substring(0, 2) + "****" + email.substring(at);
    }
}