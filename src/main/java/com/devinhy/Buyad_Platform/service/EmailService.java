package com.devinhy.Buyad_Platform.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class EmailService {

    @Value("${app.frontend-url}")
    private String frontendUrl;

    private final JavaMailSender mailSender;

    public void sendVerificationEmail(
            String email,
            String token
    ) throws MessagingException {

        String encodedToken = URLEncoder.encode(
                token,
                StandardCharsets.UTF_8
        );

        String verificationUrl =
                frontendUrl + "/verify-email?token=" + encodedToken;

        String htmlContent = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <title>Verify Your BuyAd Account</title>
                </head>

                <body style="background-color:#f3f6fb;
                             padding:30px;
                             font-family:Arial,sans-serif;">

                    <div style="max-width:500px;
                                margin:auto;
                                background:#ffffff;
                                padding:30px;
                                border-radius:8px;">

                        <h1 style="color:#0f766e;">
                            BuyAd
                        </h1>

                        <h2>Verify Your Email</h2>

                        <p>
                            Welcome to BuyAd!
                            Please verify your email address
                            to activate your account.
                        </p>

                        <a href="%s"
                           style="display:inline-block;
                                  background:#0f766e;
                                  color:white;
                                  padding:12px 20px;
                                  text-decoration:none;
                                  border-radius:5px;">
                            Verify Email
                        </a>

                        <p>
                            This verification link expires
                            after 24 hours.
                        </p>

                    </div>

                </body>
                </html>
                """.formatted(verificationUrl);

        String plainText = """
                Welcome to BuyAd!

                Please verify your email using this link:

                %s

                This link expires after 24 hours.
                """.formatted(verificationUrl);

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =
                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(email);
        helper.setSubject("Verify your BuyAd account");

        helper.setText(plainText, htmlContent);

        mailSender.send(message);
    }
}
