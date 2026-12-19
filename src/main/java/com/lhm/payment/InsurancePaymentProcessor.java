package com.lhm.payment;

import com.lhm.insurance.Insurer;

import java.util.HashMap;
import java.util.Map;

/** Bridge pattern: the payment is a claim to the insurer. */
public class InsurancePaymentProcessor implements PaymentProcessor {
    private final String claimRef;
    private final Insurer insurer;
    private final Map<String, String> statuses = new HashMap<>();

    public InsurancePaymentProcessor(String claimRef, Insurer insurer) {
        this.claimRef = claimRef;
        this.insurer = insurer;
    }

    @Override
    public boolean executePayment(String paymentId, double amount) {
        boolean approved = insurer.approveClaim(amount);
        statuses.put(paymentId, approved ? "APPROVED" : "DECLINED");
        return approved;
    }

    @Override
    public String getStatus(String paymentId) {
        return statuses.getOrDefault(paymentId, "UNKNOWN");
    }

    public String getClaimRef() { return claimRef; }
}
