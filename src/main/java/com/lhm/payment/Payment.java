package com.lhm.payment;

import com.lhm.billing.Invoice;

import java.time.LocalDate;

/**
 * Abstract payment (Bridge pattern: abstraction).
 * It holds the payment data and a PaymentProcessor, which does the actual payment.
 */
public abstract class Payment {
    private final String paymentId;
    private final Invoice invoice;
    private final double amount;
    private LocalDate paidOn;
    private PaymentStatus status = PaymentStatus.PENDING;
    private PaymentProcessor processor;      // the bridge

    protected Payment(String paymentId, Invoice invoice, double amount) {
        this.paymentId = paymentId;
        this.invoice = invoice;
        this.amount = amount;
    }

    public void setProcessor(PaymentProcessor processor) {
        this.processor = processor;
    }

    /** Each payment type checks its own rules and then passes the work to the processor. */
    public abstract boolean process();

    /** Passes the payment to the processor, then updates the status and the invoice. */
    protected boolean delegateToProcessor() {
        if (processor == null) {
            throw new IllegalStateException("No payment processor has been set for " + paymentId);
        }
        boolean approved = processor.executePayment(paymentId, amount);
        if (approved) {
            status = PaymentStatus.APPROVED;
            paidOn = LocalDate.now();
            invoice.recordPayment(paymentId, amount);
        } else {
            status = PaymentStatus.DECLINED;
        }
        return approved;
    }

    /** Navigation: Payment -> Invoice -> treatmentId (OCL: self.invoice.treatmentId). */
    public String getTreatmentId() {
        return invoice == null ? null : invoice.getTreatmentId();
    }

    public String getPaymentId() { return paymentId; }
    public Invoice getInvoice() { return invoice; }
    public double getAmount() { return amount; }
    public LocalDate getPaidOn() { return paidOn; }
    public PaymentStatus getStatus() { return status; }
    public PaymentProcessor getProcessor() { return processor; }
}
