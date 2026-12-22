package org.jecrcuniversity.notification;
import org.springframework.stereotype.Component;

@Component("email")
public class EmailNotification implements NotificationService {

        @Override
        public void sendNotification(String recipient, String message) {

            System.out.println("---------- EMAIL NOTIFICATION ----------");
            System.out.println("Email sent to: " + recipient);
            System.out.println("Message: " + message);

        }
    }
