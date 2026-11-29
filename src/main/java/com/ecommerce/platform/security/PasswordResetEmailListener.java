package com.ecommerce.platform.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class PasswordResetEmailListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordResetEmailListener.class);

    private final JavaMailSender mailSender;
    private final String senderAddress;
    private final String passwordResetUrl;

    public PasswordResetEmailListener(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String senderAddress,
            @Value("${app.security.password-reset.url}") String passwordResetUrl
    ) {
        this.mailSender = mailSender;
        this.senderAddress = senderAddress;
        this.passwordResetUrl = passwordResetUrl;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendPasswordResetEmail(PasswordResetRequestedEvent event) {
        String resetUrl = UriComponentsBuilder.fromUriString(passwordResetUrl)
                .queryParam("token", event.token())
                .build()
                .encode()
                .toUriString();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderAddress);
        message.setTo(event.email());
        message.setSubject("Redefinicao de senha");
        message.setText("""
                Ola %s,
                
                Recebemos uma solicitacao para redefinir sua senha. Use o link abaixo para escolher uma nova senha:
                %s
                
                O link expira em 30 minutos e so pode ser usado uma vez. Se voce nao solicitou a redefinicao,
                ignore esta mensagem.
                """.formatted(event.fullName(), resetUrl));

        try {
            mailSender.send(message);
        } catch (MailException exception) {
            LOGGER.error("Could not deliver a password reset email", exception);
        }
    }
}
