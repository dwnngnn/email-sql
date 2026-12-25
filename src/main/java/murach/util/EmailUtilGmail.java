package murach.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Properties;
import javax.mail.*;
import javax.mail.internet.*;

import murach.business.Email;

public class EmailUtilGmail {
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public static void sendMail(String to, String from, String subject, String body,
            boolean bodyIsHTML) throws MessagingException {
        sendMail(new Email(to, from, subject, body, bodyIsHTML));
    }

    private static void sendMail(Email email) throws MessagingException {
        String webhookUrl = getEnv("GMAIL_WEBHOOK_URL");
        if (webhookUrl != null) {
            sendViaAppsScript(email, webhookUrl);
            return;
        }
        sendViaGmailSmtp(email);
    }

    private static void sendViaAppsScript(Email email, String webhookUrl) throws MessagingException {
        String to = email.getTo() == null ? "" : email.getTo().trim();
        new InternetAddress(to, true).validate();

        String secret = getEnv("GMAIL_WEBHOOK_SECRET");
        String payload = "{"
                + "\"secret\":\"" + escapeJson(secret) + "\","
                + "\"to\":\"" + escapeJson(to) + "\","
                + "\"subject\":\"" + escapeJson(email.getSubject()) + "\","
                + "\"body\":\"" + escapeJson(email.getBody()) + "\","
                + "\"isHtml\":" + email.isBodyIsHTML()
                + "}";

        HttpRequest request = HttpRequest.newBuilder(URI.create(webhookUrl))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> res = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String body = res.body() == null ? "" : res.body().trim();
            if (res.statusCode() < 200 || res.statusCode() >= 300 || !"OK".equals(body)) {
                throw new MessagingException(
                        "Apps Script error (HTTP " + res.statusCode() + "): " + body);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new MessagingException("Interrupted while calling Gmail webhook.", e);
        } catch (IOException e) {
            throw new MessagingException("I/O error while calling Gmail webhook.", e);
        }
    }

    private static void sendViaGmailSmtp(Email email) throws MessagingException {
        String username = requireEnv("GMAIL_USERNAME");
        String password = requireEnv("GMAIL_APP_PASSWORD").replace(" ", "");

        Properties props = new Properties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "true");
        props.put("mail.smtp.ssl.checkserveridentity", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        String sender = email.getFrom();
        if (sender == null || sender.trim().isEmpty()) {
            sender = username;
        }

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(sender.trim(), true));
        message.setRecipient(Message.RecipientType.TO,
                new InternetAddress(email.getTo(), true));
        message.setSubject(email.getSubject(), StandardCharsets.UTF_8.name());
        if (email.isBodyIsHTML()) {
            message.setContent(email.getBody(), "text/html; charset=UTF-8");
        } else {
            message.setText(email.getBody(), StandardCharsets.UTF_8.name());
        }

        Transport.send(message);
    }

    private static String getEnv(String name) {
        String value = System.getenv(name);
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }

    private static String requireEnv(String name) throws MessagingException {
        String value = getEnv(name);
        if (value == null) {
            throw new MessagingException("Missing required environment variable: " + name);
        }
        return value;
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
