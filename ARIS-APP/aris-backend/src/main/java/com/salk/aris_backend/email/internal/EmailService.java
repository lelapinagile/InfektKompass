package com.salk.aris_backend.email.internal;

import com.salk.aris_backend.email.api.EmailAPI;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.validation.constraints.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * EmailService verwaltet den Versand von E-Mails in der Anwendung.
 *
 * Dieser Service stellt Funktionen zum Versand von HTML-basierten E-Mails bereit und nutzt dabei
 * Thymeleaf-Templates für die Template-Verarbeitung. Er unterstützt den Versand von E-Mails für
 * Kontoaktivierung (Magic Links) und Passwort-Zurücksetzen. Alle E-Mails werden mit strukturiertem
 * Logging und Fehlerbehandlung versendet.
 */
@Service
public class EmailService implements EmailAPI {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private static final String MAGIC_LINK_TEMPLATE = "email/magic-link-activation";
    private static final String PASSWORD_RESET_TEMPLATE = "email/password-reset";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final String fromAddress;
    private final boolean disabled;

    public EmailService(
            @Nullable @Autowired(required = false) JavaMailSender mailSender,
            TemplateEngine templateEngine,
            @Value("${mail.from:no-reply@placeholder.local}") String fromAddress,
            @Value("${mail.disabled:false}") boolean disabled
    ) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.fromAddress = fromAddress;
        this.disabled = disabled;
    }

    /**
     * Versendet eine HTML-E-Mail an einen Empfänger.
     *
     * Diese Methode erstellt eine MIME-Nachricht mit HTML-Inhalt und versendet sie über den
     * konfigurierten Mail-Server. Im Fall eines Fehlers wird eine aussagekräftige Fehlermeldung
     * geloggt und eine RuntimeException geworfen.
     *
     * @param to Die E-Mail-Adresse des Empfängers
     * @param subject Der Betreff der E-Mail
     * @param htmlBody Der HTML-Inhalt der E-Mail
     * @throws RuntimeException wenn der E-Mail-Versand fehlschlägt
     */
    private void sendHtmlEmail(String to, String subject, String htmlBody) {
        if (disabled || mailSender == null) {
            logger.info("E-Mail-Versand deaktiviert. Empfänger: {}, Betreff: {}", to, subject);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(fromAddress, "SALK Infekt Kompass");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            logger.info("E-Mail erfolgreich versandt an: {}", to);
        } catch (MessagingException e) {
            logger.error("Fehler beim E-Mail-Versand an {}: {}", to, e.getMessage());
            throw new RuntimeException("E-Mail konnte nicht zugestellt werden an: " + to, e);
        } catch (java.io.UnsupportedEncodingException e) {
            logger.error("Ungueltiger Absendername: {}", e.getMessage());
            throw new RuntimeException("Ungueltiger Absendername", e);
        }
    }

    /**
     * Versendet eine Template-basierte E-Mail an einen Empfänger.
     *
     * Diese Methode verarbeitet ein Thymeleaf-Template mit den bereitgestellten Variablen
     * zu HTML-Inhalt und versendet diesen anschließend als E-Mail.
     *
     * @param to           Die E-Mail-Adresse des Empfängers
     * @param subject      Der Betreff der E-Mail
     * @param templateName Der Name des Thymeleaf-Templates (ohne .html-Erweiterung)
     * @param context      Der Thymeleaf-Context mit allen benötigten Variablen für das Template
     */
    private void sendTemplateEmail(String to, String subject, String templateName, Context context) {
        String htmlBody = templateEngine.process(templateName, context);
        sendHtmlEmail(to, subject, htmlBody);
    }

    /**
     * Versendet eine Magic-Link oder Passwort-Reset E-Mail an einen Benutzer.
     *
     * Diese Methode versendet entweder eine Kontoaktivierungs-E-Mail oder eine Passwort-Reset-E-Mail,
     * je nachdem ob der Parameter isReset true oder false ist. Die E-Mail enthält einen persönlichen
     * Magic Link, über den der Benutzer sein Konto aktivieren oder sein Passwort zurücksetzen kann.
     *
     * @param to Der E-Mail-Adresse des Empfängers (muss gültiges E-Mail-Format haben)
     * @param magicLinkUrl Der URL des Magic Links, der in die E-Mail eingefügt wird
     * @param firstName Der Vorname des Benutzers für personalisierte Ansprache
     * @param lastName Der Nachname des Benutzers für personalisierte Ansprache
     * @param isReset true für Passwort-Reset-E-Mail, false für Kontoaktivierungs-E-Mail
     */
    @Override
    public void sendMagicLinkEmail(@Email String to, String magicLinkUrl,
                                   String firstName, String lastName, boolean isReset) {
        String subject = isReset ? "SALK Infekt Kompass - Passwort zuruecksetzen" : "SALK Infekt Kompass - Konto aktivieren";

        Context context = new Context();
        context.setVariable("firstName", firstName);
        context.setVariable("lastName", lastName);
        context.setVariable("magicLinkUrl", magicLinkUrl);

        String templateName = isReset ? PASSWORD_RESET_TEMPLATE : MAGIC_LINK_TEMPLATE;

        sendTemplateEmail(to, subject, templateName, context);
    }
}