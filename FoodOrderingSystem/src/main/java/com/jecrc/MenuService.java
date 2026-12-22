package com.jecrc;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class MenuService {

    private List<FoodItem> foodItems;

    public MenuService(List<FoodItem> foodItems) {
        this.foodItems = foodItems;
    }
    public void displayMenu() {
        System.out.println(" RESTAURANT MENU");
        for (FoodItem item : foodItems) {
            System.out.println(
                    item.getName() + " - Rs." +
                            item.getPrice()
            );
        }
    }

