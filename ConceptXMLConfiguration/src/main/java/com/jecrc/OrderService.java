package com.jecrc;

import com.jecrc.payment.PaymentService;

//@Component
public class OrderService {
    private PaymentService paymentService;
    //Constructor Injection through XML Config
    public OrderService(PaymentService paymentService) {
        this.paymentService = paymentService;
        //System.out.println("Order Service Object Created..");
    }
//    public void setPaymentService(PaymentService paymentService) {
//        this.paymentService = paymentService;
//    }
    public void placedOrder() {
        paymentService.pay();
        System.out.println("Order is Placed");
    }
}
