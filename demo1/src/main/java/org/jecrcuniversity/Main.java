package org.jecrcuniversity;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class Main {

    public static void main(String[] args) {

        AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(AppConfig.class);

        System.out.println("Spring Container Started");

        Laptop laptop = context.getBean(Laptop.class);
        laptop.startLaptop();
        context.close();
    }
}