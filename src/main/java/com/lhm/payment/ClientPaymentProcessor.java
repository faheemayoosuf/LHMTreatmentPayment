package com.lhm.payment;

import java.util.HashMap;
import java.util.Map;

/** Bridge pattern: the client pays directly (card or cash). */
public class ClientPaymentProcessor implements PaymentProcessor {
    private final String method;
    private double availableFunds;
    private final Map<String, String> statuses = new HashMap<>();

    public ClientPaymentProcessor(String method, double availableFunds) {
        this.method = method;
        this.availableFunds = availableFunds;
    }

    @Override
    public boolean executePayment(String paymentId, double amount) {
        boolean approved = amount > 0 && amount <= availableFunds;
        if (approved) {
            availableFunds -= amount;
        }
        statuses.put(paymentId, approved ? "APPROVED" : "DECLINED");
        return approved;
    }

    @Override
    public String getStatus(String paymentId) {
        return statuses.getOrDefault(paymentId, "UNKNOWN");
    }

    public String getMethod() { return method; }
    public double getAvailableFunds() { return availableFunds; }
}
