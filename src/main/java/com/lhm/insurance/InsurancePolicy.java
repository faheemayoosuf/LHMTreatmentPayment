package com.lhm.insurance;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** A client's insurance policy. Policies are created with Insurer.issuePolicy(). */
public class InsurancePolicy {
    private final String policyNo;
    private final Insurer insurer;
    private final double surchargeRate;      // default surcharge, e.g. 0.10 = 10%
    private final double coverageLimit;      // the most the insurer will pay
    private final LocalDate expiryDate;
    private final Map<String, Double> typeSurcharges = new HashMap<>();   // rates for particular treatment types

    InsurancePolicy(String policyNo, Insurer insurer, double surchargeRate,
                    double coverageLimit, LocalDate expiryDate) {
        this.policyNo = policyNo;
        this.insurer = insurer;
        this.surchargeRate = surchargeRate;
        this.coverageLimit = coverageLimit;
        this.expiryDate = expiryDate;
    }

    /** Sets a different surcharge rate for one treatment type, e.g. SURGERY. */
    public void setTypeSurcharge(String treatmentType, double rate) {
        typeSurcharges.put(treatmentType, rate);
    }

    public boolean isValid() {
        return isValid(LocalDate.now());
    }

    /** Valid up to and including the expiry date. */
    public boolean isValid(LocalDate today) {
        return !expiryDate.isBefore(today);
    }

    /** Returns the surcharge rate for this treatment type. */
    public double getSurcharge(String treatmentType) {
        return typeSurcharges.getOrDefault(treatmentType, surchargeRate);
    }

    public double getCoverage() { return coverageLimit; }

    public String getPolicyNo() { return policyNo; }
    public Insurer getInsurer() { return insurer; }
    public double getSurchargeRate() { return surchargeRate; }
    public double getCoverageLimit() { return coverageLimit; }
    public LocalDate getExpiryDate() { return expiryDate; }
}
