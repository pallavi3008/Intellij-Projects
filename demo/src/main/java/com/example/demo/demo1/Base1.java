package com.example.demo.demo1;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Base1 {
    public static class base1 {

        public static void main(String[] args) {
            SpringApplication.run(com.example.demo.demo1.Base1.class, args);
            System.out.println("--Hello--");
            ApplicationContext context = SpringApplication.run(com.example.demo.demo1.Base1.class,args);
            Main obj = context.getBean(Main.class);
            obj.code();
        }
    }
}
