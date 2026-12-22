package com.example.demo.demo;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoApplication.class, args);
		System.out.println("--Hello--");
//		Alien obj = new Alien();
//		obj.code();
		ApplicationContext context = SpringApplication.run(DemoApplication.class,args);
		Alien obj = context.getBean(Alien.class);
		obj.code();
	}

}
