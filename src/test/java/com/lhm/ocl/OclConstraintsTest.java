package com.lhm.ocl;

import com.lhm.billing.Invoice;
import com.lhm.insurance.InsurancePolicy;
import com.lhm.insurance.Insurer;
import com.lhm.payment.ClientPaymentProcessor;
import com.lhm.payment.Payment;
import com.lhm.payment.StandardTreatmentPayment;
import com.lhm.treatment.ExternalProviderService;
import com.lhm.treatment.Operation;
import com.lhm.treatment.TreatmentCourse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for the OCL rules: each rule is shown holding and being violated. */
class OclConstraintsTest {

    private TreatmentCourse course;
    private Invoice invoice;
    private Insurer insurer;

    @BeforeEach
    void setUp() {
        course = new TreatmentCourse("T1", "CHECKUP", 100.00);
        course.addService(new Operation("S1", "Check-up", 80.00));
        invoice = new Invoice("INV-1", "T1", 80.00);
        invoice.generate();
        insurer = new Insurer("I1", "SafeLife");
    }

    private static String ruleOf(Runnable action) {
        ConstraintViolationException e = assertThrows(ConstraintViolationException.class, action::run);
        return e.getRule();
    }

    // ---- invariants
    @Test
    @DisplayName("BR1 NonNegativeBaseCost")
    void negativeBaseCost() {
        OclConstraints.checkService(new Operation("S", "ok", 0.0));
        assertEquals("NonNegativeBaseCost",
                ruleOf(() -> OclConstraints.checkService(new Operation("S", "bad", -1.0))));
    }

    @Test
    @DisplayName("BR2 PositiveEstimate")
    void positiveEstimate() {
        OclConstraints.checkTreatmentCourse(course);
        assertEquals("PositiveEstimate",
                ruleOf(() -> OclConstraints.checkTreatmentCourse(new TreatmentCourse("T", "X", 0))));
    }

    @Test
    @DisplayName("BR3 CompletedHasServices")
    void completedHasServices() {
        TreatmentCourse empty = new TreatmentCourse("T", "X", 100.00);
        empty.complete(LocalDate.now());
        assertEquals("CompletedHasServices", ruleOf(() -> OclConstraints.checkTreatmentCourse(empty)));
    }

    @Test
    @DisplayName("BR4 ValidRates")
    void validRates() {
        OclConstraints.checkPolicy(insurer.issuePolicy("P1", 0.10, 500, LocalDate.of(2099, 1, 1)));
        InsurancePolicy badRate = insurer.issuePolicy("P2", 1.50, 500, LocalDate.of(2099, 1, 1));
        InsurancePolicy badLimit = insurer.issuePolicy("P3", 0.10, -5, LocalDate.of(2099, 1, 1));
        assertEquals("ValidRates", ruleOf(() -> OclConstraints.checkPolicy(badRate)));
        assertEquals("ValidRates", ruleOf(() -> OclConstraints.checkPolicy(badLimit)));
    }

    @Test
    @DisplayName("BR5-BR7 invoice invariants")
    void invoiceInvariants() {
        OclConstraints.checkInvoice(invoice);                    // holds on a new invoice

        Invoice overpaid = new Invoice("INV-2", "T2", 100.00);
        overpaid.generate();
        overpaid.recordPayment("P1", 500.00);                    // more than the total
        assertEquals("PaidNotAboveTotal", ruleOf(() -> OclConstraints.checkInvoice(overpaid)));
    }

    @Test
    @DisplayName("BR17 InvoiceLinked, PositiveAmount and navigation Payment -> Invoice -> treatmentId")
    void paymentNavigationAndMultiplicity() {
        Payment linked = new StandardTreatmentPayment("PAY-1", invoice, 80.00);
        OclConstraints.checkPayment(linked);
        assertEquals("T1", linked.getTreatmentId());

        Payment noInvoice = new StandardTreatmentPayment("PAY-2", null, 80.00);
        assertEquals("InvoiceLinked", ruleOf(() -> OclConstraints.checkPayment(noInvoice)));
        assertNull(noInvoice.getTreatmentId());

        Payment zero = new StandardTreatmentPayment("PAY-3", invoice, 0);
        assertEquals("PositiveAmount", ruleOf(() -> OclConstraints.checkPayment(zero)));
    }

    // ---- preconditions
    @Test
    @DisplayName("BR8 TreatmentCompleted")
    void treatmentCompleted() {
        assertEquals("TreatmentCompleted", ruleOf(() -> OclConstraints.requireTreatmentCompleted(course)));
        course.complete(LocalDate.now());
        OclConstraints.requireTreatmentCompleted(course);
    }

    @Test
    @DisplayName("BR9 ServiceMultiplicity (1..*)")
    void serviceMultiplicity() {
        OclConstraints.requireServicesPresent(course);
        TreatmentCourse empty = new TreatmentCourse("T", "X", 100.00);
        assertEquals("ServiceMultiplicity", ruleOf(() -> OclConstraints.requireServicesPresent(empty)));
    }

    @Test
    @DisplayName("BR10 NotAlreadyBilled (0..1)")
    void notAlreadyBilled() {
        OclConstraints.requireNoExistingInvoice(null);
        assertEquals("NotAlreadyBilled", ruleOf(() -> OclConstraints.requireNoExistingInvoice(invoice)));
    }

    @Test
    @DisplayName("BR11 RestartedOnly and RestartFeeNotYetAdded")
    void restartRules() {
        assertEquals("RestartedOnly", ruleOf(() -> OclConstraints.requireRestarted(course)));
        course.restart();
        OclConstraints.requireRestarted(course);

        OclConstraints.requireNoRestartFeeYet(invoice);
        invoice.addCharge(com.lhm.billing.ChargeType.RESTART_FEE, 50.00);
        assertEquals("RestartFeeNotYetAdded", ruleOf(() -> OclConstraints.requireNoRestartFeeYet(invoice)));
    }

    @Test
    @DisplayName("BR12 HasExternalServices and ProviderChargesNotYetAdded")
    void externalRules() {
        assertEquals("HasExternalServices", ruleOf(() -> OclConstraints.requireExternalServices(course)));
        course.addService(new ExternalProviderService("S2", "Scan", 50.00, "City Hospital", 200.00));
        OclConstraints.requireExternalServices(course);

        OclConstraints.requireNoProviderChargesYet(invoice);
        invoice.addCharge(com.lhm.billing.ChargeType.PROVIDER_CHARGES, 200.00);
        assertEquals("ProviderChargesNotYetAdded",
                ruleOf(() -> OclConstraints.requireNoProviderChargesYet(invoice)));
    }

    @Test
    @DisplayName("BR13 PayableAmount: above zero and not above the outstanding amount")
    void payableAmount() {
        OclConstraints.requirePayableAmount(invoice, 80.00);          // boundary: exactly the outstanding
        assertEquals("PayableAmount", ruleOf(() -> OclConstraints.requirePayableAmount(invoice, 80.01)));
        assertEquals("PayableAmount", ruleOf(() -> OclConstraints.requirePayableAmount(invoice, 0)));
        assertEquals("PayableAmount", ruleOf(() -> OclConstraints.requirePayableAmount(invoice, -5)));
    }

    @Test
    @DisplayName("BR14 ValidPolicyForInsurance")
    void validPolicy() {
        OclConstraints.requireValidPolicy(insurer.issuePolicy("P1", 0.1, 500, LocalDate.of(2099, 1, 1)));
        InsurancePolicy expired = insurer.issuePolicy("P2", 0.1, 500, LocalDate.of(2020, 1, 1));
        assertEquals("ValidPolicyForInsurance", ruleOf(() -> OclConstraints.requireValidPolicy(expired)));
        assertEquals("ValidPolicyForInsurance", ruleOf(() -> OclConstraints.requireValidPolicy(null)));
    }

    @Test
    @DisplayName("BR15 PaymentApproved")
    void paymentApproved() {
        Payment pending = new StandardTreatmentPayment("PAY-1", invoice, 80.00);
        assertEquals("PaymentApproved", ruleOf(() -> OclConstraints.requireApproved(pending)));
        pending.setProcessor(new ClientPaymentProcessor("CARD", 500.00));
        pending.process();
        OclConstraints.requireApproved(pending);
    }

    // ---- postconditions
    @Test
    @DisplayName("BR11 post: RestartFeeAdded")
    void restartFeeAdded() {
        assertEquals("RestartFeeAdded", ruleOf(() -> OclConstraints.ensureRestartFeeAdded(invoice, 50.00)));
        invoice.addCharge(com.lhm.billing.ChargeType.RESTART_FEE, 50.00);
        OclConstraints.ensureRestartFeeAdded(invoice, 50.00);
    }

    @Test
    @DisplayName("BR12 post: ProviderChargesMatch")
    void providerChargesMatch() {
        course.addService(new ExternalProviderService("S2", "Scan", 50.00, "City Hospital", 200.00));
        assertEquals("ProviderChargesMatch", ruleOf(() -> OclConstraints.ensureProviderChargesMatch(invoice, course)));
        invoice.addCharge(com.lhm.billing.ChargeType.PROVIDER_CHARGES, 200.00);
        OclConstraints.ensureProviderChargesMatch(invoice, course);
    }

    @Test
    @DisplayName("BR16 post: FinalCostCoversServices")
    void finalCostCoversServices() {
        OclConstraints.ensureFinalCostCoversServices(80.00, course);
        assertEquals("FinalCostCoversServices",
                ruleOf(() -> OclConstraints.ensureFinalCostCoversServices(79.00, course)));
    }
}
