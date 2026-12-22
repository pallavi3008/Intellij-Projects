package com.jecrc.payment;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

//@Qualifier("CardPayment")
@Component
public class CardPayment implements PaymentService {
    @Override
    public void pay()
    {
        System.out.println("Paid Through Card");
    }
}
