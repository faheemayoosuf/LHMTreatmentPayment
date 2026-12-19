package com.lhm.treatment;

import com.lhm.insurance.InsurancePolicy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A registered patient of LHM. */
public class Client {
    private final String clientId;
    private final String name;
    private final String contactDetails;
    private double accountBalance;   // money available to pay directly (simulated)
    private final List<TreatmentCourse> treatments = new ArrayList<>();
    private final List<InsurancePolicy> policies = new ArrayList<>();

    public Client(String clientId, String name, String contactDetails, double accountBalance) {
        this.clientId = clientId;
        this.name = name;
        this.contactDetails = contactDetails;
        this.accountBalance = accountBalance;
    }

    public void addTreatment(TreatmentCourse course) { treatments.add(course); }
    public List<TreatmentCourse> getTreatments() { return Collections.unmodifiableList(treatments); }

    public void addPolicy(InsurancePolicy policy) { policies.add(policy); }
    public List<InsurancePolicy> getPolicies() { return Collections.unmodifiableList(policies); }

    /** Returns the latest policy, or null if the client has none. */
    public InsurancePolicy getInsurancePolicy() {
        return policies.isEmpty() ? null : policies.get(policies.size() - 1);
    }

    public InsurancePolicy findPolicy(String policyNo) {
        for (InsurancePolicy p : policies) {
            if (p.getPolicyNo().equals(policyNo)) {
                return p;
            }
        }
        return null;
    }

    /** Takes money from the account. Returns false if the balance is too low. */
    public boolean debit(double amount) {
        if (amount <= 0 || amount > accountBalance) {
            return false;
        }
        accountBalance -= amount;
        return true;
    }

    public String getClientId() { return clientId; }
    public String getName() { return name; }
    public String getContactDetails() { return contactDetails; }
    public double getAccountBalance() { return accountBalance; }
}
