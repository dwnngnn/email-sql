package murach.util;

import java.nio.charset.StandardCharsets;
import java.util.Properties;
import javax.mail.*;
import javax.mail.internet.*;

import murach.business.Email;

public class EmailUtilGmail {
    public static void sendMail(String to, String from, String subject, String body,
            boolean bodyIsHTML) throws MessagingException {
        sendMail(new Email(to, from, subject, body, bodyIsHTML));
    }

    private static void sendMail(Email email) throws MessagingException {
        String username = requiredEnvironmentVariable("GMAIL_USERNAME");
        String password = requiredEnvironmentVariable("GMAIL_APP_PASSWORD");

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

    private static String requiredEnvironmentVariable(String name) throws MessagingException {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            throw new MessagingException("Missing required environment variable: " + name);
        }
        return value.trim();
    }
}
