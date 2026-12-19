package com.lhm.payment;

import com.lhm.billing.Invoice;

/** Bridge pattern: payment for an ordinary treatment with no extra fees. */
public class StandardTreatmentPayment extends Payment {

    public StandardTreatmentPayment(String paymentId, Invoice invoice, double amount) {
        super(paymentId, invoice, amount);
    }

    @Override
    public boolean process() {
        return delegateToProcessor();
    }
}
