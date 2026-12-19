package com.lhm.treatment;

/**
 * A service provided by another hospital.
 * calculateCost() gives only LHM's own cost. The other hospital's charge
 * is kept separate and billed on its own invoice line.
 */
public class ExternalProviderService extends Service {
    private final String providerName;
    private final double providerCharge;

    public ExternalProviderService(String serviceId, String description, double baseCost,
                                   String providerName, double providerCharge) {
        super(serviceId, description, baseCost);
        this.providerName = providerName;
        this.providerCharge = providerCharge;
    }

    public String getProviderName() { return providerName; }
    public double getProviderCharge() { return providerCharge; }

    @Override
    public double calculateCost() {
        return getBaseCost();
    }
}
