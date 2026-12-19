package com.lhm.payment;

import com.lhm.billing.Invoice;

/** Bridge pattern: payment for a treatment with services from other hospitals. */
public class ExternalServiceTreatmentPayment extends Payment {

    public ExternalServiceTreatmentPayment(String paymentId, Invoice invoice, double amount) {
        super(paymentId, invoice, amount);
    }

    @Override
    public boolean process() {
        if (getInvoice().getProviderCharges() <= 0) {
            throw new IllegalStateException("An external-service invoice must include the provider charges");
        }
        return delegateToProcessor();
    }
}
