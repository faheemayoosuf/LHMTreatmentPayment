package com.lhm;

import com.lhm.insurance.InsurancePolicy;
import com.lhm.insurance.Insurer;
import com.lhm.system.LHMSystem;
import com.lhm.treatment.Client;
import com.lhm.treatment.ExternalProviderService;
import com.lhm.treatment.Medication;
import com.lhm.treatment.Operation;
import com.lhm.treatment.TreatmentCourse;

import java.time.LocalDate;

/**
 * Seed (test) data used by Main and by the tests.
 * Each treatment covers one flow of the use case:
 *
 *  T001  C001  CHECKUP        services 175.00                       -> client pays
 *  T002  C002  SURGERY        restarted + external, insured         -> insurer + client balance
 *  T003  C001  CONSULTATION   not completed                         -> rule violation
 *  T004  C003  VACCINATION    expired policy                        -> falls back to client
 *  T005  C004  CHECKUP        client has only 10.00                 -> payment declined
 *  T006  C005  CHECKUP        insured, inside coverage              -> insurer pays everything
 *  T007  C001  SPECIALIST     external service, not restarted       -> client pays
 */
public final class SeedData {

    private SeedData() { }

    public static LHMSystem createSystem() {
        LHMSystem system = new LHMSystem();
        LocalDate done = LocalDate.now().minusDays(1);
        Insurer safeLife = new Insurer("INS-1", "SafeLife Insurance");

        // C001: pays directly
        Client c001 = new Client("C001", "Aisha Khan", "aisha@example.com", 2000.00);
        system.registerClient(c001);

        TreatmentCourse t001 = new TreatmentCourse("T001", "CHECKUP", 200.00);
        t001.addService(new Operation("S-101", "Consultation", 150.00));
        t001.addService(new Medication("S-102", "Vitamin tablets (per box)", 12.50, 2));
        t001.complete(done);
        system.registerTreatment(c001, t001);

        TreatmentCourse t003 = new TreatmentCourse("T003", "CONSULTATION", 100.00);
        t003.addService(new Operation("S-301", "Follow-up consultation", 80.00));
        system.registerTreatment(c001, t003);                       // never completed

        TreatmentCourse t007 = new TreatmentCourse("T007", "SPECIALIST", 300.00);
        t007.addService(new ExternalProviderService("S-701", "Cardiology consultation",
                50.00, "Gulf Hospital", 200.00));
        t007.complete(done);
        system.registerTreatment(c001, t007);

        // C002: insured, restarted surgery with an external scan
        Client c002 = new Client("C002", "Omar Ali", "omar@example.com", 500.00);
        system.registerClient(c002);
        InsurancePolicy p9001 = safeLife.issuePolicy("POL-9001", 0.10, 2000.00, LocalDate.of(2099, 12, 31));
        p9001.setTypeSurcharge("SURGERY", 0.15);
        c002.addPolicy(p9001);

        TreatmentCourse t002 = new TreatmentCourse("T002", "SURGERY", 2500.00);
        t002.addService(new Operation("S-201", "Knee arthroscopy", 1500.00));
        t002.addService(new Medication("S-202", "Post-operative painkillers", 20.00, 10));
        t002.addService(new ExternalProviderService("S-203", "MRI scan", 100.00, "City Hospital", 300.00));
        t002.restart();
        t002.complete(done);
        system.registerTreatment(c002, t002);

        // C003: policy has expired
        Client c003 = new Client("C003", "Sara Nasser", "sara@example.com", 300.00);
        system.registerClient(c003);
        c003.addPolicy(safeLife.issuePolicy("POL-OLD", 0.10, 1000.00, LocalDate.of(2020, 1, 1)));

        TreatmentCourse t004 = new TreatmentCourse("T004", "VACCINATION", 100.00);
        t004.addService(new Operation("S-401", "Flu vaccination", 90.00));
        t004.complete(done);
        system.registerTreatment(c003, t004);

        // C004: not enough money
        Client c004 = new Client("C004", "Yusuf Rahman", "yusuf@example.com", 10.00);
        system.registerClient(c004);
        TreatmentCourse t005 = new TreatmentCourse("T005", "CHECKUP", 150.00);
        t005.addService(new Operation("S-501", "Full check-up", 120.00));
        t005.complete(done);
        system.registerTreatment(c004, t005);

        // C005: insured, treatment inside the coverage limit, no money of her own
        Client c005 = new Client("C005", "Lina Haddad", "lina@example.com", 0.00);
        system.registerClient(c005);
        c005.addPolicy(safeLife.issuePolicy("POL-9002", 0.10, 1000.00, LocalDate.of(2099, 12, 31)));
        TreatmentCourse t006 = new TreatmentCourse("T006", "CHECKUP", 600.00);
        t006.addService(new Operation("S-601", "Dental check-up and cleaning", 500.00));
        t006.complete(done);
        system.registerTreatment(c005, t006);

        return system;
    }
}
