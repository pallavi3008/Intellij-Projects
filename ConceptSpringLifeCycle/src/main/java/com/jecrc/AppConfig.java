package com.jecrc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = "com.jecrc")
public class AppConfig {
    @Bean
    public String createBean(){
        return "Hello from Bean";
    }
//    public void demo(){
//        System.out.println("Demo method called");
//    }
//    @Bean
//    public Integer numberBean(){
//        return 40;
//    }
//    @Bean
//    public CartService getCartBean(){
//        return new CartService();
//    }
    @Bean(initMethod = "start", destroyMethod = "stop")
    public CartService getCartBean(){
        return new CartService();
    }
}
