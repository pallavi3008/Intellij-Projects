package com.jecrc.payment;

public class CardPaymentService implements PaymentService{
    @Override
    public void pay() {
        System.out.println("Paid Via Card");
    }
}
