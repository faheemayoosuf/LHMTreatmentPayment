package com.lhm.billing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The bill for a treatment course.
 * It stores only the amount paid and the payment ids, so billing does not
 * depend on the payment package.
 */
public class Invoice {
    private final String invoiceNo;
    private final String treatmentId;
    private final double serviceTotal;
    private double restartFee;
    private double providerCharges;
    private double surcharge;
    private double totalAmount;
    private double amountPaid;
    private InvoiceStatus status = InvoiceStatus.DRAFT;
    private final List<String> paymentIds = new ArrayList<>();

    public Invoice(String invoiceNo, String treatmentId, double serviceTotal) {
        this.invoiceNo = invoiceNo;
        this.treatmentId = treatmentId;
        this.serviceTotal = Money.round(serviceTotal);
    }

    /** Opens the invoice: works out the total and sets the status to UNPAID. */
    public void generate() {
        recalculateTotal();
        status = InvoiceStatus.UNPAID;
    }

    public void addCharge(ChargeType type, double amount) {
        requireGenerated();
        if (amount < 0) {
            throw new IllegalArgumentException("A charge cannot be negative: " + amount);
        }
        double value = Money.round(amount);
        switch (type) {
            case RESTART_FEE -> restartFee += value;
            case PROVIDER_CHARGES -> providerCharges += value;
            case SURCHARGE -> surcharge += value;
        }
        recalculateTotal();
    }

    /** Records an approved payment and updates the status. */
    public void recordPayment(String paymentId, double amount) {
        requireGenerated();
        amountPaid = Money.round(amountPaid + amount);
        paymentIds.add(paymentId);
        status = Money.isZero(getOutstanding()) ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID;
    }

    public double getOutstanding() {
        return Money.round(totalAmount - amountPaid);
    }

    private void recalculateTotal() {
        totalAmount = Money.round(serviceTotal + restartFee + providerCharges + surcharge);
    }

    private void requireGenerated() {
        if (status == InvoiceStatus.DRAFT) {
            throw new IllegalStateException("Invoice " + invoiceNo + " has not been generated yet");
        }
    }

    public String getInvoiceNo() { return invoiceNo; }
    public String getTreatmentId() { return treatmentId; }
    public double getServiceTotal() { return serviceTotal; }
    public double getRestartFee() { return restartFee; }
    public double getProviderCharges() { return providerCharges; }
    public double getSurcharge() { return surcharge; }
    public double getTotalAmount() { return totalAmount; }
    public double getAmountPaid() { return amountPaid; }
    public InvoiceStatus getStatus() { return status; }
    public List<String> getPaymentIds() { return Collections.unmodifiableList(paymentIds); }
}
