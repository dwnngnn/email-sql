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
    private static final URI BREVO_API_URI = URI.create("https://api.brevo.com/v3/smtp/email");
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static void sendMail(String to, String from, String subject, String body,
            boolean bodyIsHTML) throws MessagingException {
        sendMail(new Email(to, from, subject, body, bodyIsHTML));
    }

    private static void sendMail(Email email) throws MessagingException {
        String brevoApiKey = optionalEnvironmentVariable("BREVO_API_KEY");
        if (brevoApiKey != null) {
            sendViaBrevoApi(email, brevoApiKey);
            return;
        }
        sendViaGmailSmtp(email);
    }

    private static void sendViaBrevoApi(Email email, String apiKey) throws MessagingException {
        String sender = email.getFrom();
        if (sender == null || sender.trim().isEmpty()) {
            sender = optionalEnvironmentVariable("BREVO_SENDER_EMAIL");
        }
        if (sender == null) {
            sender = optionalEnvironmentVariable("GMAIL_USERNAME");
        }
        if (sender == null) {
            throw new MessagingException(
                    "Missing required environment variable: BREVO_SENDER_EMAIL (or GMAIL_USERNAME)");
        }
        sender = sender.trim();

        String to = email.getTo() == null ? "" : email.getTo().trim();
        new InternetAddress(sender, true).validate();
        new InternetAddress(to, true).validate();

        String contentField = email.isBodyIsHTML() ? "htmlContent" : "textContent";
        String payload = "{"
                + "\"sender\":{\"email\":\"" + escapeJson(sender) + "\"},"
                + "\"to\":[{\"email\":\"" + escapeJson(to) + "\"}],"
                + "\"subject\":\"" + escapeJson(email.getSubject()) + "\","
                + "\"" + contentField + "\":\"" + escapeJson(email.getBody()) + "\""
                + "}";

        HttpRequest request = HttpRequest.newBuilder(BREVO_API_URI)
                .timeout(Duration.ofSeconds(15))
                .header("accept", "application/json")
                .header("content-type", "application/json; charset=UTF-8")
                .header("api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                throw new MessagingException(
                        "Brevo API error (HTTP " + status + "): " + response.body());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new MessagingException("Interrupted while sending email via Brevo API.", e);
        } catch (IOException e) {
            throw new MessagingException("I/O error while sending email via Brevo API.", e);
        }
    }

    private static void sendViaGmailSmtp(Email email) throws MessagingException {
        String username = requiredEnvironmentVariable("GMAIL_USERNAME");
        String password = requiredEnvironmentVariable("GMAIL_APP_PASSWORD").replace(" ", "");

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
        sender = sender.trim();

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(sender, true));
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

    private static String optionalEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private static String requiredEnvironmentVariable(String name) throws MessagingException {
        String value = optionalEnvironmentVariable(name);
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
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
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
