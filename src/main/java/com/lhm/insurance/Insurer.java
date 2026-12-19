package com.lhm.insurance;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** An insurance company. It issues policies, verifies them and approves claims. */
public class Insurer {
    private final String insurerId;
    private final String name;
    private final Map<String, InsurancePolicy> policies = new HashMap<>();

    public Insurer(String insurerId, String name) {
        this.insurerId = insurerId;
        this.name = name;
    }

    public InsurancePolicy issuePolicy(String policyNo, double surchargeRate,
                                       double coverageLimit, LocalDate expiryDate) {
        InsurancePolicy policy = new InsurancePolicy(policyNo, this, surchargeRate, coverageLimit, expiryDate);
        policies.put(policyNo, policy);
        return policy;
    }

    /** True if this insurer issued the policy and it has not expired. */
    public boolean verifyPolicy(String policyNo) {
        InsurancePolicy policy = policies.get(policyNo);
        return policy != null && policy.isValid();
    }

    /** Simplified: any amount above zero is approved. */
    public boolean approveClaim(double amount) {
        return amount > 0;
    }

    public String getInsurerId() { return insurerId; }
    public String getName() { return name; }
}
