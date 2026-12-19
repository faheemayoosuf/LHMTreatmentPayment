package com.lhm.payment;

/**
 * Payment processor interface (Bridge pattern: implementor).
 * Payment only uses this interface, so processors can be swapped.
 */
public interface PaymentProcessor {

    /** Tries to take the amount. Returns true if approved. */
    boolean executePayment(String paymentId, double amount);

    /** Returns APPROVED, DECLINED or UNKNOWN for a payment. */
    String getStatus(String paymentId);
}
