package br.com.maternidade.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final String smtpHost;
    private final String smtpUsername;
    private final String smtpKey;
    private final String senderEmail;
    private final String senderName;
    private final String frontendUrl;

    public SmtpEmailSender(
            JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String smtpHost,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${spring.mail.password:}") String smtpKey,
            @Value("${app.smtp.sender-email:}") String senderEmail,
            @Value("${app.smtp.sender-name:Maternidade}") String senderName,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.smtpHost = smtpHost;
        this.smtpUsername = smtpUsername;
        this.smtpKey = smtpKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void enviarCodigoVerificacao(String destinatario, String nome, String codigo) {
        if (smtpHost.isBlank() || senderEmail.isBlank()) {
            throw new EmailDeliveryException("Configure SMTP_HOST e SMTP_SENDER_EMAIL para enviar e-mails.", null);
        }
        if (smtpUsername.isBlank() || smtpKey.isBlank()) {
            throw new EmailDeliveryException(
                    "Configure BREVO_SMTP_LOGIN e BREVO_SMTP_KEY para enviar e-mails pelo SMTP da Brevo.", null);
        }

        String link = UriComponentsBuilder.fromUriString(frontendUrl.replaceAll("/+$", ""))
                .path("/verificar-email")
                .queryParam("email", destinatario)
                .queryParam("codigo", codigo)
                .build()
                .encode()
                .toUriString();
        String nomeSeguro = escaparHtml(nome);
        String html = """
                <p>Olá, %s!</p>
                <p>Use o código abaixo para confirmar seu e-mail no Maternidade:</p>
                <p style="font-size:28px;font-weight:bold;letter-spacing:6px">%s</p>
                <p>O código expira em 15 minutos.</p>
                <p><a href="%s">Confirmar meu e-mail</a></p>
                """                .formatted(nomeSeguro, codigo, escaparHtml(link));
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(new InternetAddress(senderEmail, senderName, "UTF-8"));
            helper.setTo(destinatario);
            helper.setSubject("Confirme seu e-mail - Maternidade");
            helper.setText(
                    "Olá, " + nome + "!\n\nUse o código " + codigo
                            + " para confirmar seu e-mail. O código expira em 15 minutos.\n\n" + link,
                    html);
            mailSender.send(message);
        } catch (MailException | MessagingException | UnsupportedEncodingException exception) {
            throw new EmailDeliveryException("Não foi possível enviar o e-mail de verificação.", exception);
        }
    }

    private String escaparHtml(String valor) {
        return valor.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
