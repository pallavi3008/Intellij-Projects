package com.jecrc.payment;

public class UpiPaymentService implements PaymentService {
    @Override
    public void pay() {
        System.out.println("Paid Through UPI");
    }
}
