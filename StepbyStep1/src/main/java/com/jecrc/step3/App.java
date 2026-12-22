package com.jecrc.step3;
import...
public class App {
    public static void main(String[] args) {
        ApplicationContext context = new ClassPathXmlApplicationContext("spring.xml");

        Alien obj1 = (Alien) context.getBean("alien");
        obj.code();

        Alien obj2 = (Alien) context.getBean("alien");
        obj.code();

    }
}