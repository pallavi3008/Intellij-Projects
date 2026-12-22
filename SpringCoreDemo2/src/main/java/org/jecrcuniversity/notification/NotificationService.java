//package org.jecrcuniversitty.notification;
//
//public interface notificationService {
//
//        void sendNotification(String recipient, String message);
//
//    }
package org.jecrcuniversity.notification;

import org.jecrcuniversity.User;

public interface NotificationService {
    void sendNotification(String recipient, String message);
}
