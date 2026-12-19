package com.lhm.ocl;

import com.lhm.billing.Invoice;
import com.lhm.billing.InvoiceStatus;
import com.lhm.billing.Money;
import com.lhm.insurance.InsurancePolicy;
import com.lhm.payment.Payment;
import com.lhm.payment.PaymentStatus;
import com.lhm.treatment.ExternalProviderService;
import com.lhm.treatment.Service;
import com.lhm.treatment.TreatmentCourse;

/**
 * The OCL business rules written as Java methods.
 * Each method is one OCL constraint, and the OCL text is in the comment above it.
 * A method throws ConstraintViolationException when its rule is broken.
 * check... = invariant, require... = precondition, ensure... = postcondition.
 */
public final class OclConstraints {

    private OclConstraints() { }

    private static void must(boolean condition, String rule, String message) {
        if (!condition) {
            throw new ConstraintViolationException(rule, message);
        }
    }

    // ------------------------------------------------------------------ invariants

    /**
     * BR1 (Service)
     * <pre>context Service inv NonNegativeBaseCost: self.baseCost >= 0</pre>
     */
    public static void checkService(Service s) {
        must(s.getBaseCost() >= 0, "NonNegativeBaseCost",
                "Service " + s.getServiceId() + " has a negative base cost");
    }

    /**
     * BR2 and BR3 (TreatmentCourse)
     * <pre>
     * context TreatmentCourse inv PositiveEstimate: self.estimatedCost > 0
     * context TreatmentCourse inv CompletedHasServices:
     *     self.isCompleted() implies self.services->notEmpty()
     * </pre>
     */
    public static void checkTreatmentCourse(TreatmentCourse c) {
        must(c.getEstimatedCost() > 0, "PositiveEstimate",
                "Treatment " + c.getTreatmentId() + " needs an estimate above zero");
        must(!c.isCompleted() || !c.getServices().isEmpty(), "CompletedHasServices",
                "Completed treatment " + c.getTreatmentId() + " has no services");
    }

    /**
     * BR4 (InsurancePolicy), including the multiplicity "each policy has exactly one insurer"
     * <pre>
     * context InsurancePolicy inv ValidRates:
     *     self.coverageLimit >= 0 and self.surchargeRate >= 0 and self.surchargeRate <= 1
     * context InsurancePolicy inv HasOneInsurer: self.insurer->notEmpty()
     * </pre>
     */
    public static void checkPolicy(InsurancePolicy p) {
        must(p.getCoverageLimit() >= 0 && p.getSurchargeRate() >= 0 && p.getSurchargeRate() <= 1,
                "ValidRates", "Policy " + p.getPolicyNo() + " has an invalid coverage limit or surcharge rate");
        must(p.getInsurer() != null, "HasOneInsurer",
                "Policy " + p.getPolicyNo() + " has no insurer");
    }

    /**
     * BR5, BR6 and BR7 (Invoice), including the multiplicity Invoice 1 - 1..* Payment
     * <pre>
     * context Invoice inv TotalIsSumOfCharges:
     *     self.totalAmount = self.serviceTotal + self.restartFee + self.providerCharges + self.surcharge
     * context Invoice inv PaidNotAboveTotal: self.amountPaid <= self.totalAmount
     * context Invoice inv PaidHasPayments:
     *     self.status = InvoiceStatus::PAID implies self.paymentIds->size() >= 1
     * </pre>
     */
    public static void checkInvoice(Invoice i) {
        double sum = i.getServiceTotal() + i.getRestartFee() + i.getProviderCharges() + i.getSurcharge();
        must(Math.abs(i.getTotalAmount() - sum) < Money.EPSILON, "TotalIsSumOfCharges",
                "Invoice " + i.getInvoiceNo() + " total does not equal the sum of its charges");
        must(i.getAmountPaid() <= i.getTotalAmount() + Money.EPSILON, "PaidNotAboveTotal",
                "Invoice " + i.getInvoiceNo() + " has been paid more than its total");
        must(i.getStatus() != InvoiceStatus.PAID || i.getPaymentIds().size() >= 1, "PaidHasPayments",
                "Invoice " + i.getInvoiceNo() + " is PAID but has no payments");
    }

    /**
     * BR17 - NAVIGATION and multiplicity (every Payment belongs to exactly one Invoice)
     * <pre>
     * context Payment inv InvoiceLinked: self.invoice->notEmpty()
     * context Payment inv PositiveAmount: self.amount > 0
     * context Payment::getTreatmentId(): String
     * body: self.invoice.treatmentId
     * </pre>
     */
    public static void checkPayment(Payment p) {
        must(p.getInvoice() != null, "InvoiceLinked",
                "Payment " + p.getPaymentId() + " is not linked to an invoice");
        must(p.getAmount() > 0, "PositiveAmount",
                "Payment " + p.getPaymentId() + " must have an amount above zero");
    }

    // -------------------------------------------------------------- preconditions

    /**
     * BR8
     * <pre>
     * context LHMSystem::payForTreatment(treatmentId: String, method: PaymentMethod): Payment
     * pre TreatmentCompleted: self.treatments->exists(t | t.treatmentId = treatmentId and t.isCompleted())
     * </pre>
     * (the same rule guards calculateFinalCost)
     */
    public static void requireTreatmentCompleted(TreatmentCourse c) {
        must(c.isCompleted(), "TreatmentCompleted",
                "Treatment " + c.getTreatmentId() + " is not complete, so it cannot be paid yet");
    }

    /**
     * BR9 - multiplicity TreatmentCourse 1 - 1..* Service
     * <pre>
     * context LHMSystem::calculateFinalCost(treatmentId: String): Real
     * pre ServiceMultiplicity: self.treatments->any(t | t.treatmentId = treatmentId).services->size() >= 1
     * </pre>
     */
    public static void requireServicesPresent(TreatmentCourse c) {
        must(c.getServices().size() >= 1, "ServiceMultiplicity",
                "Treatment " + c.getTreatmentId() + " has no services to charge");
    }

    /**
     * BR10 - multiplicity TreatmentCourse 1 - 0..1 Invoice (a treatment is billed once)
     * <pre>
     * context LHMSystem::payForTreatment(treatmentId: String, method: PaymentMethod): Payment
     * pre NotAlreadyBilled: self.invoices->select(i | i.treatmentId = treatmentId)->isEmpty()
     * </pre>
     */
    public static void requireNoExistingInvoice(Invoice existing) {
        must(existing == null, "NotAlreadyBilled",
                "This treatment has already been billed");
    }

    /**
     * BR11
     * <pre>
     * context LHMSystem::addRestartFee(treatmentId: String)
     * pre RestartedOnly: self.treatments->any(t | t.treatmentId = treatmentId).restarted = true
     * </pre>
     */
    public static void requireRestarted(TreatmentCourse c) {
        must(c.isRestarted(), "RestartedOnly",
                "The restart fee applies only to a restarted treatment");
    }

    /**
     * BR11 (continued): the fee is added only once
     * <pre>
     * context LHMSystem::addRestartFee(treatmentId: String)
     * pre RestartFeeNotYetAdded: self.invoiceOf(treatmentId).restartFee = 0
     * </pre>
     */
    public static void requireNoRestartFeeYet(Invoice i) {
        must(Money.isZero(i.getRestartFee()), "RestartFeeNotYetAdded",
                "The restart fee has already been added to invoice " + i.getInvoiceNo());
    }

    /**
     * BR12
     * <pre>
     * context LHMSystem::addExternalProviderCharges(treatmentId: String)
     * pre HasExternalServices: self.treatments->any(t | t.treatmentId = treatmentId)
     *     .services->exists(s | s.oclIsTypeOf(ExternalProviderService))
     * </pre>
     */
    public static void requireExternalServices(TreatmentCourse c) {
        must(c.getServices().stream().anyMatch(s -> s instanceof ExternalProviderService),
                "HasExternalServices", "Treatment " + c.getTreatmentId() + " has no external services");
    }

    /**
     * BR12 (continued): charges are added only once
     * <pre>
     * context LHMSystem::addExternalProviderCharges(treatmentId: String)
     * pre ProviderChargesNotYetAdded: self.invoiceOf(treatmentId).providerCharges = 0
     * </pre>
     */
    public static void requireNoProviderChargesYet(Invoice i) {
        must(Money.isZero(i.getProviderCharges()), "ProviderChargesNotYetAdded",
                "Provider charges have already been added to invoice " + i.getInvoiceNo());
    }

    /**
     * BR13
     * <pre>
     * context LHMSystem::settlePayment(invoiceNo: String, amount: Real, method: PaymentMethod): Payment
     * pre PayableAmount: amount > 0 and amount <= self.invoiceByNo(invoiceNo).outstanding()
     * </pre>
     */
    public static void requirePayableAmount(Invoice i, double amount) {
        must(amount > 0 && amount <= i.getOutstanding() + Money.EPSILON, "PayableAmount",
                "Amount " + Money.round(amount) + " must be above zero and not above the outstanding "
                        + i.getOutstanding());
    }

    /**
     * BR14
     * <pre>
     * context LHMSystem::settlePayment(invoiceNo: String, amount: Real, method: PaymentMethod): Payment
     * pre ValidPolicyForInsurance: method = PaymentMethod::INSURANCE implies
     *     (policy->notEmpty() and policy.isValid())
     * </pre>
     * where policy is the policy of the client who owns the treatment.
     */
    public static void requireValidPolicy(InsurancePolicy p) {
        must(p != null && p.isValid(), "ValidPolicyForInsurance",
                "Insurance payment needs a policy that exists and has not expired");
    }

    /**
     * BR15
     * <pre>
     * context LHMSystem::issueReceipt(paymentId: String)
     * pre PaymentApproved: self.payments->any(p | p.paymentId = paymentId).status = PaymentStatus::APPROVED
     * </pre>
     */
    public static void requireApproved(Payment p) {
        must(p.getStatus() == PaymentStatus.APPROVED, "PaymentApproved",
                "A receipt can only be issued for an approved payment");
    }

    // ------------------------------------------------------------- postconditions

    /**
     * BR11 (post)
     * <pre>
     * context LHMSystem::addRestartFee(treatmentId: String)
     * post RestartFeeAdded: self.invoiceOf(treatmentId).restartFee = RESTART_FEE
     * </pre>
     */
    public static void ensureRestartFeeAdded(Invoice i, double expectedFee) {
        must(Math.abs(i.getRestartFee() - expectedFee) < Money.EPSILON, "RestartFeeAdded",
                "The restart fee on invoice " + i.getInvoiceNo() + " should be " + expectedFee);
    }

    /**
     * BR12 (post)
     * <pre>
     * context LHMSystem::addExternalProviderCharges(treatmentId: String)
     * post ProviderChargesMatch: self.invoiceOf(treatmentId).providerCharges =
     *     self.treatments->any(t | t.treatmentId = treatmentId).services
     *         ->select(s | s.oclIsTypeOf(ExternalProviderService))
     *         ->collect(s | s.oclAsType(ExternalProviderService).providerCharge)->sum()
     * </pre>
     */
    public static void ensureProviderChargesMatch(Invoice i, TreatmentCourse c) {
        must(Math.abs(i.getProviderCharges() - c.calculateExternalCharges()) < Money.EPSILON,
                "ProviderChargesMatch", "Provider charges on invoice " + i.getInvoiceNo()
                        + " do not match the external services");
    }

    /**
     * BR16 (post)
     * <pre>
     * context LHMSystem::calculateFinalCost(treatmentId: String): Real
     * post FinalCostCoversServices: result >= self.treatments->any(t | t.treatmentId = treatmentId)
     *     .calculateServiceTotal()
     * </pre>
     */
    public static void ensureFinalCostCoversServices(double result, TreatmentCourse c) {
        must(result + Money.EPSILON >= c.calculateServiceTotal(), "FinalCostCoversServices",
                "The final cost cannot be lower than the total of the services");
    }
}
