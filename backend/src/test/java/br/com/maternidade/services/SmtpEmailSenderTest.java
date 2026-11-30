package br.com.maternidade.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class SmtpEmailSenderTest {

    @Test
    void deveRecusarEnvioQuandoHostSmtpOuRemetenteNaoEstiverConfigurado() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        SmtpEmailSender sender = new SmtpEmailSender(
                mailSender, "", "usuario", "smtp-key",
                "maternidade@example.com", "Maternidade", "http://localhost:5173");

        assertThatThrownBy(() -> sender.enviarCodigoVerificacao(
                "destinatario@example.com", "Maria", "12345678"))
                .isInstanceOf(EmailDeliveryException.class)
                .hasMessage("Configure SMTP_HOST e SMTP_SENDER_EMAIL para enviar e-mails.");

        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void deveEnviarCodigoPeloJavaMailSender() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        SmtpEmailSender sender = new SmtpEmailSender(
                mailSender, "smtp-relay.brevo.com", "usuario@brevo.example", "smtp-key",
                "maternidade@example.com", "Maternidade", "http://localhost:5173");

        sender.enviarCodigoVerificacao("destinatario@example.com", "Maria", "12345678");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void deveExigirLoginEChaveSmtpDaBrevo() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        SmtpEmailSender sender = new SmtpEmailSender(
                mailSender, "smtp-relay.brevo.com", "", "",
                "maternidade@example.com", "Maternidade", "http://localhost:5173");

        assertThatThrownBy(() -> sender.enviarCodigoVerificacao(
                "destinatario@example.com", "Maria", "12345678"))
                .isInstanceOf(EmailDeliveryException.class)
                .hasMessage("Configure BREVO_SMTP_LOGIN e BREVO_SMTP_KEY para enviar e-mails pelo SMTP da Brevo.");

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
