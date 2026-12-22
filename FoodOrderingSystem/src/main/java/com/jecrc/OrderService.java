package com.jecrc;

import org.springframework.stereotype.Component;
import java.util.Map;
@Component
public class OrderService {

    private MenuService menuService;

    // Constructor Dependency Injection
    public OrderService(MenuService menuService) {
        this.menuService = menuService;
    }

    public void placeOrder(Map<Integer, Integer> orders) {

        double total = 0;

        System.out.println("\n========== ORDER RECEIPT ==========");

        System.out.printf("%-15s %-10s %-10s%n",
                "Food", "Quantity", "Price");

        for (Map.Entry<Integer, Integer> entry
                : orders.entrySet()) {

            FoodItem item =
                    menuService.notify(entry.getKey());

            if (item == null) {
                System.out.println(
                        "Invalid Food ID: " + entry.getKey()
                );
                continue;
            }

            int quantity = entry.getValue();

            double itemTotal = item.getPrice() * quantity;

            total += itemTotal;

            System.out.printf("%-15s %-10d Rs.%.2f%n",
                    item.getName(),
                    quantity,
                    itemTotal);
        }

        System.out.printf("Total Bill: Rs.%.2f%n", total);
        System.out.println("Thank you for ordering!");

    }
}
