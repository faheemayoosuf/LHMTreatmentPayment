package com.lhm.payment;

import com.lhm.billing.ChargeType;
import com.lhm.billing.Invoice;
import com.lhm.billing.InvoiceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the Bridge pattern. The tests use their own StubProcessor, which shows
 * the benefit of the PaymentProcessor interface: no real client or insurer is needed.
 */
class PaymentBridgeTest {

    /** A test double that approves or declines on demand and remembers what it was asked. */
    private static class StubProcessor implements PaymentProcessor {
        private final boolean approve;
        private int calls;
        private double lastAmount;

        StubProcessor(boolean approve) { this.approve = approve; }

        @Override
        public boolean executePayment(String paymentId, double amount) {
            calls++;
            lastAmount = amount;
            return approve;
        }

        @Override
        public String getStatus(String paymentId) { return approve ? "APPROVED" : "DECLINED"; }
    }

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = new Invoice("INV-1", "T1", 100.00);
        invoice.generate();
    }

    @Test
    @DisplayName("An approved standard payment records itself on the invoice")
    void standardApproved() {
        Payment payment = new StandardTreatmentPayment("PAY-1", invoice, 100.00);
        StubProcessor stub = new StubProcessor(true);
        payment.setProcessor(stub);

        assertTrue(payment.process());
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertNotNull(payment.getPaidOn());
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        assertEquals(1, stub.calls);
        assertEquals(100.00, stub.lastAmount, 0.001);
    }

    @Test
    @DisplayName("A declined payment leaves the invoice unpaid")
    void declined() {
        Payment payment = new StandardTreatmentPayment("PAY-1", invoice, 100.00);
        payment.setProcessor(new StubProcessor(false));

        assertFalse(payment.process());
        assertEquals(PaymentStatus.DECLINED, payment.getStatus());
        assertEquals(InvoiceStatus.UNPAID, invoice.getStatus());
        assertEquals(0.0, invoice.getAmountPaid(), 0.001);
    }

    @Test
    @DisplayName("Processing without a processor is an error")
    void noProcessor() {
        Payment payment = new StandardTreatmentPayment("PAY-1", invoice, 100.00);
        assertThrows(IllegalStateException.class, payment::process);
    }

    @Test
    @DisplayName("The processor can be swapped at run time (the bridge)")
    void swapProcessor() {
        Payment payment = new StandardTreatmentPayment("PAY-1", invoice, 100.00);
        payment.setProcessor(new StubProcessor(false));
        assertFalse(payment.process());

        payment.setProcessor(new StubProcessor(true));
        assertTrue(payment.process());
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
    }

    @Test
    @DisplayName("A restarted payment needs the restart fee on the invoice")
    void restartedNeedsFee() {
        Payment withoutFee = new RestartedTreatmentPayment("PAY-1", invoice, 100.00);
        withoutFee.setProcessor(new StubProcessor(true));
        assertThrows(IllegalStateException.class, withoutFee::process);

        invoice.addCharge(ChargeType.RESTART_FEE, 50.00);
        Payment withFee = new RestartedTreatmentPayment("PAY-2", invoice, 150.00);
        withFee.setProcessor(new StubProcessor(true));
        assertTrue(withFee.process());
    }

    @Test
    @DisplayName("An external-service payment needs provider charges on the invoice")
    void externalNeedsCharges() {
        Payment withoutCharges = new ExternalServiceTreatmentPayment("PAY-1", invoice, 100.00);
        withoutCharges.setProcessor(new StubProcessor(true));
        assertThrows(IllegalStateException.class, withoutCharges::process);

        invoice.addCharge(ChargeType.PROVIDER_CHARGES, 200.00);
        Payment withCharges = new ExternalServiceTreatmentPayment("PAY-2", invoice, 300.00);
        withCharges.setProcessor(new StubProcessor(true));
        assertTrue(withCharges.process());
    }

    @Test
    @DisplayName("ClientPaymentProcessor approves up to the available funds and then declines")
    void clientProcessorFunds() {
        ClientPaymentProcessor processor = new ClientPaymentProcessor("CARD", 100.00);
        assertTrue(processor.executePayment("P1", 60.00));
        assertFalse(processor.executePayment("P2", 60.00));
        assertEquals("APPROVED", processor.getStatus("P1"));
        assertEquals("DECLINED", processor.getStatus("P2"));
        assertEquals("UNKNOWN", processor.getStatus("P3"));
        assertEquals(40.00, processor.getAvailableFunds(), 0.001);
    }

    @Test
    @DisplayName("ClientPaymentProcessor declines zero and negative amounts")
    void clientProcessorBoundary() {
        ClientPaymentProcessor processor = new ClientPaymentProcessor("CASH", 100.00);
        assertFalse(processor.executePayment("P1", 0));
        assertFalse(processor.executePayment("P2", -10));
    }
}
