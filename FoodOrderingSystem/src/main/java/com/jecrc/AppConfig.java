package com.jecrc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ComponentScan;

@Configuration
@ComponentScan(basePackages = "com.food")
public class AppConfig {

    @Bean
    public FoodItem pizza() {
        return new FoodItem(1, "Pizza", 250);
    }

    @Bean
    public FoodItem burger() {
        return new FoodItem(2, "Burger", 120);
    }

    @Bean
    public FoodItem sandwich() {
        return new FoodItem(3, "Sandwich", 100);
    }

    @Bean
    public FoodItem pasta() {
        return new FoodItem(4, "Pasta", 180);
    }
}