package Notification;

@Component
public class smsNotification implements Notification {
    public void sendMessage()
    {
        System.out.println(" SMS Notification Send");
    }
}
