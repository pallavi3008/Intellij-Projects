package org.jecrcf;

import org.jecrcf.payment.paymentService;
import org.springframework.beans.factory.annotation.Autowired;

//@Component
public class OrderService {
    //field Injection Method
    //@Autowired
    private paymentService service;

    ///Constructor Injection
   @Autowired
    public OrderService()
    {
        this.service = service;
    }

    //setter injection method
//    @Autowired
//    public void OrderService(paymentService service){
//        this.service = service();
//    }
    //@Autowired
    public void placeOrder()
    {
        service.pay();
        System.out.println("Order Placed");

    }

    public void setService(paymentService payment) {

    }
}
