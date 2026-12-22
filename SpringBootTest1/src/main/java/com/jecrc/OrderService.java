package com.jecrc;

import com.jecrc.payment.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
@Component
public class OrderService {

    private PaymentService paymentService;
    //Constructor Injection
//    public OrderService(PaymentService paymentService) {
//        this.paymentService = paymentService;
//    }
    @Autowired
    public void setPaymentService(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
    public void placedOrder() {
        paymentService.pay();
        System.out.println("Order is Placed");
    }
}
