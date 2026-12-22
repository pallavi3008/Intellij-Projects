package org.jecrcuniversity.notification;
import org.springframework.stereotype.Component;

@Component("sms")
public class SmsNotification implements NotificationService {

    @Override
    public void sendNotification(String recipient, String message) {

        System.out.println("------------ SMS NOTIFICATION -----------");
        System.out.println("SMS sent to: " + recipient);
        System.out.println("Message: " + message);

    }
}