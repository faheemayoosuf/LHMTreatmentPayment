package com.lhm.system;

import com.lhm.SeedData;
import com.lhm.billing.Invoice;
import com.lhm.billing.InvoiceStatus;
import com.lhm.ocl.ConstraintViolationException;
import com.lhm.payment.ClientPaymentProcessor;
import com.lhm.payment.ExternalServiceTreatmentPayment;
import com.lhm.payment.InsurancePaymentProcessor;
import com.lhm.payment.Payment;
import com.lhm.payment.PaymentMethod;
import com.lhm.payment.PaymentStatus;
import com.lhm.payment.RestartedTreatmentPayment;
import com.lhm.payment.StandardTreatmentPayment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests: the whole use case, driven through LHMSystem with the seed data.
 * Each test matches one flow of the Task 1 use case description.
 */
class LHMSystemTest {

    private LHMSystem system;

    @BeforeEach
    void setUp() {
        system = SeedData.createSystem();
        system.setOutput(new PrintStream(OutputStream.nullOutputStream()));   // keep test output clean
    }

    private static String ruleOf(Runnable action) {
        return assertThrows(ConstraintViolationException.class, action::run).getRule();
    }

    @Test
    @DisplayName("Main scenario: client pays a standard treatment")
    void clientPaysStandardTreatment() {
        Payment payment = system.payForTreatment("T001", PaymentMethod.CLIENT);
        Invoice invoice = system.getInvoiceOf("T001");

        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertTrue(payment instanceof StandardTreatmentPayment);
        assertEquals("T001", payment.getTreatmentId());               // navigation Payment -> Invoice -> treatment
        assertTrue(payment.getProcessor() instanceof ClientPaymentProcessor);
        assertEquals(175.00, invoice.getTotalAmount(), 0.001);
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        assertEquals(1825.00, system.getClient("C001").getAccountBalance(), 0.001);
        assertEquals(1, system.getReceipts().size());
    }

    @Test
    @DisplayName("Alt flow 4.1 + 4.2 + 6.1: restarted, external services, insurance with surcharge and balance")
    void insuredRestartedTreatmentWithExternalServices() {
        Payment last = system.payForTreatment("T002", PaymentMethod.INSURANCE);
        Invoice invoice = system.getInvoiceOf("T002");

        assertEquals(1800.00, invoice.getServiceTotal(), 0.001);
        assertEquals(50.00, invoice.getRestartFee(), 0.001);
        assertEquals(300.00, invoice.getProviderCharges(), 0.001);
        assertEquals(270.00, invoice.getSurcharge(), 0.001);            // 15% SURGERY surcharge on 1800
        assertEquals(2420.00, invoice.getTotalAmount(), 0.001);
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());

        assertEquals(2, system.getPayments().size());
        Payment insurerPayment = system.getPayments().get(0);
        assertTrue(insurerPayment instanceof RestartedTreatmentPayment);
        assertTrue(insurerPayment.getProcessor() instanceof InsurancePaymentProcessor);
        assertEquals(2000.00, insurerPayment.getAmount(), 0.001);       // coverage limit
        assertEquals(420.00, last.getAmount(), 0.001);                  // client balance
        assertTrue(last.getProcessor() instanceof ClientPaymentProcessor);
        assertEquals(80.00, system.getClient("C002").getAccountBalance(), 0.001);
    }

    @Test
    @DisplayName("Insurance covering the whole invoice needs no client payment")
    void insuranceCoversEverything() {
        Payment payment = system.payForTreatment("T006", PaymentMethod.INSURANCE);
        Invoice invoice = system.getInvoiceOf("T006");

        assertEquals(550.00, invoice.getTotalAmount(), 0.001);          // 500 + 10% surcharge
        assertEquals(1, system.getPayments().size());
        assertTrue(payment.getProcessor() instanceof InsurancePaymentProcessor);
        assertEquals(0.00, system.getClient("C005").getAccountBalance(), 0.001);
    }

    @Test
    @DisplayName("Alt flow 4.2: external service without restart uses ExternalServiceTreatmentPayment")
    void externalServiceTreatment() {
        Payment payment = system.payForTreatment("T007", PaymentMethod.CLIENT);
        assertTrue(payment instanceof ExternalServiceTreatmentPayment);
        assertEquals(250.00, system.getInvoiceOf("T007").getTotalAmount(), 0.001);
    }

    @Test
    @DisplayName("Exception flow 6.2: expired policy falls back to payment by the client")
    void expiredPolicyFallsBackToClient() {
        Payment payment = system.payForTreatment("T004", PaymentMethod.INSURANCE);
        Invoice invoice = system.getInvoiceOf("T004");

        assertTrue(payment.getProcessor() instanceof ClientPaymentProcessor);
        assertEquals(0.00, invoice.getSurcharge(), 0.001);
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
    }

    @Test
    @DisplayName("Exception flow 7.1: declined payment leaves the invoice unpaid and issues no receipt")
    void declinedPayment() {
        Payment payment = system.payForTreatment("T005", PaymentMethod.CLIENT);

        assertEquals(PaymentStatus.DECLINED, payment.getStatus());
        assertEquals(InvoiceStatus.UNPAID, system.getInvoiceOf("T005").getStatus());
        assertEquals(10.00, system.getClient("C004").getAccountBalance(), 0.001);
        assertEquals(0, system.getReceipts().size());
    }

    @Test
    @DisplayName("Exception flow 3.1: an incomplete treatment cannot be paid")
    void incompleteTreatment() {
        assertEquals("TreatmentCompleted", ruleOf(() -> system.payForTreatment("T003", PaymentMethod.CLIENT)));
        assertNull(system.getInvoiceOf("T003"));
    }

    @Test
    @DisplayName("A treatment cannot be billed twice")
    void noDoubleBilling() {
        system.payForTreatment("T001", PaymentMethod.CLIENT);
        assertEquals("NotAlreadyBilled", ruleOf(() -> system.payForTreatment("T001", PaymentMethod.CLIENT)));
    }

    @Test
    @DisplayName("Unknown treatment id is rejected")
    void unknownTreatment() {
        assertThrows(IllegalArgumentException.class, () -> system.payForTreatment("NOPE", PaymentMethod.CLIENT));
    }

    @Test
    @DisplayName("calculateFinalCost = services + restart fee + provider charges")
    void finalCost() {
        assertEquals(2150.00, system.calculateFinalCost("T002"), 0.001);   // 1800 + 50 + 300
        assertNull(system.getInvoiceOf("T002"));                    // calculating does not create an invoice
        assertEquals(175.00, system.calculateFinalCost("T001"), 0.001);
        assertEquals("TreatmentCompleted", ruleOf(() -> system.calculateFinalCost("T003")));
    }

    @Test
    @DisplayName("verifyInsurancePolicy: valid, expired and unknown policies")
    void verifyPolicy() {
        assertTrue(system.verifyInsurancePolicy("POL-9001"));
        assertFalse(system.verifyInsurancePolicy("POL-OLD"));
        assertFalse(system.verifyInsurancePolicy("POL-UNKNOWN"));
    }

    @Test
    @DisplayName("addRestartFee and addExternalProviderCharges respect their preconditions")
    void feePreconditions() {
        system.payForTreatment("T001", PaymentMethod.CLIENT);       // plain treatment
        assertEquals("RestartedOnly", ruleOf(() -> system.addRestartFee("T001")));
        assertEquals("HasExternalServices", ruleOf(() -> system.addExternalProviderCharges("T001")));

        system.payForTreatment("T002", PaymentMethod.INSURANCE);    // fees already added once
        assertEquals("RestartFeeNotYetAdded", ruleOf(() -> system.addRestartFee("T002")));
        assertEquals("ProviderChargesNotYetAdded", ruleOf(() -> system.addExternalProviderCharges("T002")));
    }

    @Test
    @DisplayName("settlePayment rejects amounts above the outstanding balance and insurance without a policy")
    void settlePaymentPreconditions() {
        system.payForTreatment("T005", PaymentMethod.CLIENT);       // declined, so the invoice is still open
        String invoiceNo = system.getInvoiceOf("T005").getInvoiceNo();

        assertEquals("PayableAmount", ruleOf(() -> system.settlePayment(invoiceNo, 500.00, PaymentMethod.CLIENT)));
        assertEquals("ValidPolicyForInsurance",
                ruleOf(() -> system.settlePayment(invoiceNo, 100.00, PaymentMethod.INSURANCE)));
    }

    @Test
    @DisplayName("issueReceipt only works for an approved payment")
    void receiptNeedsApprovedPayment() {
        Payment declined = system.payForTreatment("T005", PaymentMethod.CLIENT);
        assertEquals("PaymentApproved", ruleOf(() -> system.issueReceipt(declined.getPaymentId())));
        assertThrows(IllegalArgumentException.class, () -> system.issueReceipt("PAY-UNKNOWN"));
    }
}
