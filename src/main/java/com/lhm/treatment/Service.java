package com.lhm.treatment;

/**
 * Base class for treatment services (abstraction).
 * Each subclass works out its own cost.
 */
public abstract class Service {
    private final String serviceId;
    private final String description;
    private final double baseCost;

    protected Service(String serviceId, String description, double baseCost) {
        this.serviceId = serviceId;
        this.description = description;
        this.baseCost = baseCost;
    }

    public String getServiceId() { return serviceId; }
    public String getDescription() { return description; }
    public double getBaseCost() { return baseCost; }

    /** Each subclass calculates its own cost (polymorphism). */
    public abstract double calculateCost();
}
