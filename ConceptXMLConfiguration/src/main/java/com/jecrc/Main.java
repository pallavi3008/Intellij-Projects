package com.jecrc;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

public class Main {
    public static void main(String[] args)
    {
       // ApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class);
        //1. get Bean by Type
        ClassPathXmlApplicationContext context = new ClassPathXmlApplicationContext("bean.xml");
//        OrderService order = context.getBean(OrderService.class);
//        order.placedOrder();
        //2. get Bean by ID
//        OrderService order2 = context.getBean("orderService1", OrderService.class);
//        order2.placedOrder();
//        PaymentService paymentService = context.getBean(PaymentService.class);
//        paymentService.pay();
        //3.Call by name Attribute
//        OrderService order2 = context.getBean("orderServiceBean1", OrderService.class);
//        order2.placedOrder();
//        PaymentService paymentService = context.getBean(PaymentService.class);
//        paymentService.pay();
        //4. Dependency Injection by XML  // Calling by both
//        OrderService order = context.getBean("orderService", OrderService.class);
//        order.placedOrder();

        //Access of UserService Bean
        UserService user = context.getBean("userService", UserService.class);
       // System.out.println("User Name is : " + user.getUserNames());
        context.close();

    }
}
