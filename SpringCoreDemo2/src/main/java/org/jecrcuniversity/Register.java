package org.jecrcuniversity;

import org.jecrcuniversity.notification.NotificationService;
import org.springframework.stereotype.Component;

import java.util.Map;

    @Component
    public class Register {

        private final Map<String, NotificationService> notificationServices;

        public Register(Map<String, NotificationService> notificationServices) {
            this.notificationServices = notificationServices;
        }

        public void registerStudent(User user, Event event, String notificationType) {

            System.out.println("\n========== EVENT REGISTRATION ==========");

            System.out.println("Student Name: " + user.getName());
            System.out.println("Event Name: " + event.getEventName());
            System.out.println("Venue: " + event.getVenue());
            System.out.println("Date: " + event.getDate());

            NotificationService notificationService =
                    notificationServices.get(notificationType.toLowerCase());

            if (notificationService == null) {
                throw new IllegalArgumentException(
                        "Invalid notification type: " + notificationType);
            }

            String recipient;

            if (notificationType.equalsIgnoreCase("email")) {
                recipient = user.getEmail();
            } else {
                recipient = user.getPhone();
            }

            String message = "Hello " + user.getName()
                    + ", your registration for "
                    + event.getEventName()
                    + " is successful!";

            notificationService.sendNotification(recipient, message);

            System.out.println("Registration completed successfully!");
            System.out.println("========================================\n");
        }
    }

