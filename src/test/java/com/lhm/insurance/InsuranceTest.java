package com.lhm.insurance;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Insurer and InsurancePolicy. */
class InsuranceTest {

    private Insurer insurer;

    @BeforeEach
    void setUp() {
        insurer = new Insurer("INS-1", "SafeLife");
    }

    @Test
    @DisplayName("A policy with a future expiry date is valid")
    void futurePolicyIsValid() {
        assertTrue(insurer.issuePolicy("P1", 0.10, 1000, LocalDate.of(2099, 1, 1)).isValid());
    }

    @Test
    @DisplayName("A policy with a past expiry date is not valid")
    void expiredPolicyIsNotValid() {
        assertFalse(insurer.issuePolicy("P2", 0.10, 1000, LocalDate.of(2020, 1, 1)).isValid());
    }

    @Test
    @DisplayName("Boundary: a policy is still valid on its expiry date, but not the day after")
    void expiryBoundary() {
        LocalDate expiry = LocalDate.of(2030, 6, 30);
        InsurancePolicy policy = insurer.issuePolicy("P3", 0.10, 1000, expiry);
        assertTrue(policy.isValid(expiry));
        assertFalse(policy.isValid(expiry.plusDays(1)));
    }

    @Test
    @DisplayName("Default surcharge applies unless the treatment type has its own rate")
    void surchargeRates() {
        InsurancePolicy policy = insurer.issuePolicy("P4", 0.10, 1000, LocalDate.of(2099, 1, 1));
        policy.setTypeSurcharge("SURGERY", 0.15);
        assertEquals(0.10, policy.getSurcharge("CHECKUP"), 0.0001);
        assertEquals(0.15, policy.getSurcharge("SURGERY"), 0.0001);
    }

    @Test
    @DisplayName("Coverage is the policy's coverage limit")
    void coverage() {
        assertEquals(1500.00, insurer.issuePolicy("P5", 0.10, 1500, LocalDate.of(2099, 1, 1)).getCoverage(), 0.001);
    }

    @Test
    @DisplayName("Insurer verifies only its own valid policies")
    void verifyPolicy() {
        insurer.issuePolicy("GOOD", 0.10, 1000, LocalDate.of(2099, 1, 1));
        insurer.issuePolicy("OLD", 0.10, 1000, LocalDate.of(2020, 1, 1));
        assertTrue(insurer.verifyPolicy("GOOD"));
        assertFalse(insurer.verifyPolicy("OLD"));
        assertFalse(insurer.verifyPolicy("UNKNOWN"));
    }

    @Test
    @DisplayName("Claims are approved only for positive amounts")
    void approveClaim() {
        assertTrue(insurer.approveClaim(100.00));
        assertFalse(insurer.approveClaim(0));
        assertFalse(insurer.approveClaim(-1));
    }
}
