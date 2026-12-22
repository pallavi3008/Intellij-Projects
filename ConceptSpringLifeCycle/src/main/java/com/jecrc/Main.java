package com.jecrc;

import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class Main {
    public static void main(String[] args)
    {
        System.out.println("Hello");
        ApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class);
//        ConfigurableApplicationContext configurableContext =  new AnnotationConfigApplicationContext(AppConfig.class);
//        OrderService order = context.getBean(OrderService.class);
//        order.placeOrder();
//        String beanValue = context.getBean(String.class);
//        System.out.println(beanValue);
//        Integer num = context.getBean(Integer.class);
//        System.out.println(num);
//        AppConfig obj = context.getBean(AppConfig.class);
//        obj.demo();
        CartService cart = context.getBean(CartService.class);
        //cart.getValue(1);
        System.out.println(cart.getValue(1));
//        context.close();
    }
}
