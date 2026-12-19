package com.lhm.billing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Invoice and Money. */
class InvoiceTest {

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = new Invoice("INV-1", "T1", 100.00);
    }

    @Test
    @DisplayName("generate() sets the total and the status UNPAID")
    void generate() {
        invoice.generate();
        assertEquals(100.00, invoice.getTotalAmount(), 0.001);
        assertEquals(InvoiceStatus.UNPAID, invoice.getStatus());
    }

    @Test
    @DisplayName("addCharge adds each charge type to the total")
    void addCharges() {
        invoice.generate();
        invoice.addCharge(ChargeType.RESTART_FEE, 50.00);
        invoice.addCharge(ChargeType.PROVIDER_CHARGES, 200.00);
        invoice.addCharge(ChargeType.SURCHARGE, 10.00);
        assertEquals(50.00, invoice.getRestartFee(), 0.001);
        assertEquals(200.00, invoice.getProviderCharges(), 0.001);
        assertEquals(10.00, invoice.getSurcharge(), 0.001);
        assertEquals(360.00, invoice.getTotalAmount(), 0.001);
    }

    @Test
    @DisplayName("Charges cannot be added before the invoice is generated")
    void chargeBeforeGenerate() {
        assertThrows(IllegalStateException.class, () -> invoice.addCharge(ChargeType.SURCHARGE, 5.00));
    }

    @Test
    @DisplayName("A negative charge is rejected")
    void negativeCharge() {
        invoice.generate();
        assertThrows(IllegalArgumentException.class, () -> invoice.addCharge(ChargeType.SURCHARGE, -1.00));
    }

    @Test
    @DisplayName("A part payment makes the invoice PARTIALLY_PAID")
    void partPayment() {
        invoice.generate();
        invoice.recordPayment("PAY-1", 40.00);
        assertEquals(InvoiceStatus.PARTIALLY_PAID, invoice.getStatus());
        assertEquals(60.00, invoice.getOutstanding(), 0.001);
    }

    @Test
    @DisplayName("Paying the full amount makes the invoice PAID")
    void fullPayment() {
        invoice.generate();
        invoice.recordPayment("PAY-1", 40.00);
        invoice.recordPayment("PAY-2", 60.00);
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        assertEquals(2, invoice.getPaymentIds().size());
    }

    @Test
    @DisplayName("Money.round avoids floating-point noise (0.1 + 0.2)")
    void rounding() {
        assertEquals(0.30, Money.round(0.1 + 0.2), 0.0000001);
        assertTrue(Money.isZero(0.001));
        assertFalse(Money.isZero(0.01));
    }
}
