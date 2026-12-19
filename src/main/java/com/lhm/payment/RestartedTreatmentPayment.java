package com.lhm.payment;

import com.lhm.billing.Invoice;

/** Bridge pattern: payment for a restarted treatment. The invoice must include the restart fee. */
public class RestartedTreatmentPayment extends Payment {

    public RestartedTreatmentPayment(String paymentId, Invoice invoice, double amount) {
        super(paymentId, invoice, amount);
    }

    @Override
    public boolean process() {
        if (getInvoice().getRestartFee() <= 0) {
            throw new IllegalStateException("A restarted treatment's invoice must include the restart fee");
        }
        return delegateToProcessor();
    }
}
