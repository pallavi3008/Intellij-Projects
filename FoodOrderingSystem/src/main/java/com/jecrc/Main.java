package com.jecrc;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

public class MainApp {

    public static void main(String[] args) {

        // Start Spring IoC Container
        AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(AppConfig.class);
        // Get Spring-managed beans
        MenuService menuService =
                context.getBean(MenuService.class);
        OrderService orderService =
                context.getBean(OrderService.class);
        Scanner sc = new Scanner(System.in);
        Map<Integer, Integer> orders = new LinkedHashMap<>();
        System.out.println("WELCOME TO FOOD ORDERING SYSTEM");
        menuService.displayMenu();

        while (true) {
            System.out.print(
                    "\nEnter Food ID (0 to finish): "
            );
            int id = sc.nextInt();

            if (id == 0) {
                break;
            }

            System.out.print("Enter Quantity: ");
            int quantity = sc.nextInt();

            if (quantity <= 0) {
                System.out.println("Invalid quantity!");
                continue;
            }
            if (menuService.notify(id) == null) {
                System.out.println("Invalid Food ID!");
                continue;
            }

            orders.merge(id, quantity, Integer::sum);

            System.out.println("Item added to order!");
        }

        if (!orders.isEmpty()) {
            orderService.placeOrder(orders);
        } else {
            System.out.println("No items ordered.");
        }

        sc.close();

        // Close Spring Container
        context.close();
    }
}