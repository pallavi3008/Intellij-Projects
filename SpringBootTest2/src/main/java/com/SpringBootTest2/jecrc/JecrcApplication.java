package com.SpringBootTest2.jecrc;

import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class JecrcApplication {

	public static void main(String[] args) {
		ApplicationContext Context = SpringApplication.run(JecrcApplication.class, args);
        //PaymentGateway paymentGateway = Context.getBean(PaymentGateway.class);
        //1. Set valuese using Bean Object
//		PaymentGateway.setType("PAYTM");
//		PaymentGateway.setRetryCount(5);
//		//2. Get values using Bean Object
//		System.out.println("Payment Type: " + paymentGateway.getType());
//		System.out.println("Retry Count: " + paymentGateway.getRetryCount());
		//3. Through Payment Propertise
//		System.out.println("Payment Type: " + paymentGateway.getType());
//		System.out.println("Retry Count: " + paymentGateway.getRetryCount());
//		System.out.println("Enabled: " + paymentGateway.isEnabled());
//		System.out.println("Timeout: " + paymentGateway.getTimeout());
		//paymentGateway.print();

	}
}