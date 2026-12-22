package com.jecrc;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.HashMap;
//Example of InitializingBean
//@Component
//public class CartService implements InitializingBean {
public class CartService implements BeanNameAware, ApplicationContextAware, DisposableBean {

    Map<Integer,String> mp;
    public CartService(){
        mp = new HashMap<>();
        System.out.println("Cart Service Constructor Created");
    }
//    @Override
//    public void afterPropertiesSet() throws Exception {
//        System.out.println("Initializing CallBack");
//        mp.put(1,"Pallavi");
//        mp.put(2,"Pooja");
//    }

    public void start()
    {
        System.out.println("Now Bean is Ready");
        mp.put(1,"Pallavi");
        mp.put(2,"Pooja");
    }
    @PreDestroy
    public void end()
    {
        mp.clear();
        System.out.println("Bean is getting Destroyed");
    }
    public void addToCart()
    {
        System.out.println("Added to Cart");
    }
  //Check whether the map returns a value or not
    public String getValue(int key)
    {
        return mp.get(key);
    }
    @Override
    public void setBeanName(String name) {
        System.out.println("Bean Name is: "+name);
    }
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        System.out.println("Application Context Name is: "+applicationContext.getClass());
    }
    @Override
    public void destroy() throws Exception {
        System.out.println("Bean is Destroyed");
    }
}
