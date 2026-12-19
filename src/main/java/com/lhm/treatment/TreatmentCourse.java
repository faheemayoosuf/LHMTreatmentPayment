package com.lhm.treatment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A course of treatment for one client.
 * It owns its list of services (composition).
 */
public class TreatmentCourse {
    private final String treatmentId;
    private final String treatmentType;
    private final double estimatedCost;
    private double finalCost;
    private LocalDate completionDate;
    private boolean restarted;
    private final List<Service> services = new ArrayList<>();

    public TreatmentCourse(String treatmentId, String treatmentType, double estimatedCost) {
        this.treatmentId = treatmentId;
        this.treatmentType = treatmentType;
        this.estimatedCost = estimatedCost;
    }

    public void addService(Service service) {
        services.add(service);
    }

    // Returns a read-only list, so other classes cannot change the services (encapsulation).
    public List<Service> getServices() {
        return Collections.unmodifiableList(services);
    }

    public boolean isCompleted() {
        return completionDate != null;
    }

    public void complete(LocalDate date) {
        this.completionDate = date;
    }

    /** A restarted treatment has to be completed again. */
    public void restart() {
        this.restarted = true;
        this.completionDate = null;
    }

    // Adds up the cost of every service (polymorphism).
    public double calculateServiceTotal() {
        double total = 0;
        for (Service s : services) {
            total += s.calculateCost();
        }
        return total;
    }

    public boolean hasExternalServices() {
        return services.stream().anyMatch(s -> s instanceof ExternalProviderService);
    }

    /** Total of the charges set by other hospitals. */
    public double calculateExternalCharges() {
        return services.stream()
                .filter(s -> s instanceof ExternalProviderService)
                .mapToDouble(s -> ((ExternalProviderService) s).getProviderCharge())
                .sum();
    }

    public String getTreatmentId() { return treatmentId; }
    public String getTreatmentType() { return treatmentType; }
    public double getEstimatedCost() { return estimatedCost; }
    public double getFinalCost() { return finalCost; }
    public void setFinalCost(double finalCost) { this.finalCost = finalCost; }
    public LocalDate getCompletionDate() { return completionDate; }
    public boolean isRestarted() { return restarted; }
}
