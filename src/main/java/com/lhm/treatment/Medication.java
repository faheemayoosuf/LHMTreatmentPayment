package com.lhm.treatment;

/** Medicine or tablets. Cost = price of one unit x quantity. */
public class Medication extends Service {
    private final int quantity;

    /** baseCost is the price of one unit. */
    public Medication(String serviceId, String description, double baseCost, int quantity) {
        super(serviceId, description, baseCost);
        this.quantity = quantity;
    }

    public int getQuantity() { return quantity; }

    @Override
    public double calculateCost() {
        return getBaseCost() * quantity;
    }
}
