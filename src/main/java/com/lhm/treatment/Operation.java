package com.lhm.treatment;

/** An operation, consultation, check-up or vaccination. It costs its base cost. */
public class Operation extends Service {

    public Operation(String serviceId, String description, double baseCost) {
        super(serviceId, description, baseCost);
    }

    @Override
    public double calculateCost() {
        return getBaseCost();
    }
}
