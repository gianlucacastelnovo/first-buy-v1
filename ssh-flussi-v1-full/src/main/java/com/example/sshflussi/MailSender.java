package com.example.sshflussi;

import jakarta.mail.*;
import jakarta.mail.internet.*;

import java.io.File;
import java.util.Properties;

public class MailSender {

    public static void send(
            String host,
            int port,
            String user,
            String pwd,
            String from,
            String to,
            String subject,
            File attachment
    ) throws Exception {

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", "" + port);
        props.put("mail.smtp.auth", "true");

        Session session = Session.getInstance(props,
                new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(user, pwd);
                    }
                });

        MimeMessage msg = new MimeMessage(session);
        msg.setFrom(new InternetAddress(from));
        msg.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
        msg.setSubject(subject);

        MimeBodyPart part = new MimeBodyPart();
        part.attachFile(attachment);

        Multipart multi = new MimeMultipart();
        multi.addBodyPart(part);
        msg.setContent(multi);

        Transport.send(msg);
        System.out.println("MAIL SENT → " + to);
    }
}
