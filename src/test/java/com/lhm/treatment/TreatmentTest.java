package com.lhm.treatment;

import com.lhm.insurance.Insurer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the treatment package: services, treatment course and client. */
class TreatmentTest {

    private TreatmentCourse course;

    @BeforeEach
    void setUp() {
        course = new TreatmentCourse("T-X", "SURGERY", 1000.00);
        course.addService(new Operation("S1", "Operation", 500.00));
        course.addService(new Medication("S2", "Tablets", 5.50, 3));
        course.addService(new ExternalProviderService("S3", "Scan", 50.00, "City Hospital", 200.00));
    }

    @Test
    @DisplayName("Operation costs its base cost")
    void operationCost() {
        assertEquals(500.00, new Operation("S", "Op", 500.00).calculateCost(), 0.001);
    }

    @Test
    @DisplayName("Medication costs unit cost x quantity")
    void medicationCost() {
        assertEquals(16.50, new Medication("S", "Tablets", 5.50, 3).calculateCost(), 0.001);
    }

    @Test
    @DisplayName("External service costs only LHM's own cost; the provider charge is separate")
    void externalServiceCost() {
        ExternalProviderService s = new ExternalProviderService("S", "Scan", 50.00, "City Hospital", 200.00);
        assertEquals(50.00, s.calculateCost(), 0.001);
        assertEquals(200.00, s.getProviderCharge(), 0.001);
    }

    @Test
    @DisplayName("Polymorphism: the course totals services of different types")
    void serviceTotalUsesPolymorphism() {
        assertEquals(566.50, course.calculateServiceTotal(), 0.001);   // 500 + 16.5 + 50
    }

    @Test
    @DisplayName("External charges are summed separately")
    void externalCharges() {
        assertTrue(course.hasExternalServices());
        assertEquals(200.00, course.calculateExternalCharges(), 0.001);
    }

    @Test
    @DisplayName("A course without external services has no external charges")
    void noExternalServices() {
        TreatmentCourse plain = new TreatmentCourse("T-Y", "CHECKUP", 100.00);
        plain.addService(new Operation("S", "Check-up", 80.00));
        assertFalse(plain.hasExternalServices());
        assertEquals(0.0, plain.calculateExternalCharges(), 0.001);
    }

    @Test
    @DisplayName("A course is completed once it has a completion date")
    void completion() {
        assertFalse(course.isCompleted());
        course.complete(LocalDate.now());
        assertTrue(course.isCompleted());
    }

    @Test
    @DisplayName("Restarting marks the course restarted and not completed")
    void restart() {
        course.complete(LocalDate.now());
        course.restart();
        assertTrue(course.isRestarted());
        assertFalse(course.isCompleted());
    }

    @Test
    @DisplayName("Encapsulation: the services list cannot be changed from outside")
    void servicesListIsReadOnly() {
        assertThrows(UnsupportedOperationException.class,
                () -> course.getServices().add(new Operation("S9", "Extra", 1.0)));
    }

    @Test
    @DisplayName("Client debit succeeds with enough money and fails without")
    void clientDebit() {
        Client client = new Client("C", "Test", "t@example.com", 100.00);
        assertTrue(client.debit(60.00));
        assertEquals(40.00, client.getAccountBalance(), 0.001);
        assertFalse(client.debit(60.00));
        assertEquals(40.00, client.getAccountBalance(), 0.001);
        assertFalse(client.debit(-5.00));
    }

    @Test
    @DisplayName("getInsurancePolicy returns the latest policy, or null")
    void clientPolicy() {
        Client client = new Client("C", "Test", "t@example.com", 0);
        assertNull(client.getInsurancePolicy());
        Insurer insurer = new Insurer("I", "Insurer");
        client.addPolicy(insurer.issuePolicy("P1", 0.1, 100, LocalDate.of(2099, 1, 1)));
        client.addPolicy(insurer.issuePolicy("P2", 0.1, 100, LocalDate.of(2099, 1, 1)));
        assertEquals("P2", client.getInsurancePolicy().getPolicyNo());
        assertNotNull(client.findPolicy("P1"));
        assertNull(client.findPolicy("NOPE"));
    }
}
