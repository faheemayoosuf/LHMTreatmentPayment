package com.lhm;

import com.lhm.billing.Invoice;
import com.lhm.ocl.ConstraintViolationException;
import com.lhm.payment.Payment;
import com.lhm.payment.PaymentMethod;
import com.lhm.system.LHMSystem;

/** Console demo of Pay for Treatment, with one scenario for each flow. */
public class Main {

    public static void main(String[] args) {
        LHMSystem system = SeedData.createSystem();

        run(system, "A. Standard treatment, client pays",
                "T001", PaymentMethod.CLIENT);
        run(system, "B. Restarted treatment with external services, insured (insurer pays up to the limit, client pays the balance)",
                "T002", PaymentMethod.INSURANCE);
        run(system, "C. Treatment not completed (OCL precondition fails)",
                "T003", PaymentMethod.CLIENT);
        run(system, "D. Insurance chosen but the policy has expired (falls back to the client)",
                "T004", PaymentMethod.INSURANCE);
        run(system, "E. Client has too little money (payment declined)",
                "T005", PaymentMethod.CLIENT);
        run(system, "F. Insurance covers the whole invoice",
                "T006", PaymentMethod.INSURANCE);
        run(system, "G. External service, not restarted, client pays",
                "T007", PaymentMethod.CLIENT);
        run(system, "H. Paying the same treatment twice (OCL precondition fails)",
                "T001", PaymentMethod.CLIENT);
    }

    private static void run(LHMSystem system, String title, String treatmentId, PaymentMethod method) {
        System.out.println("\n=== " + title + " ===");
        try {
            Payment payment = system.payForTreatment(treatmentId, method);
            printInvoice(system.getInvoiceOf(treatmentId));
            System.out.println("Last payment: " + payment.getPaymentId() + " " + payment.getStatus()
                    + " via " + payment.getProcessor().getClass().getSimpleName()
                    + " (" + payment.getClass().getSimpleName() + ")");
        } catch (ConstraintViolationException e) {
            System.out.println("Rule violated -> " + e.getMessage());
        }
    }

    private static void printInvoice(Invoice i) {
        System.out.printf("Invoice %s [%s]: services %.2f + restart %.2f + providers %.2f + surcharge %.2f"
                        + " = total %.2f, paid %.2f, outstanding %.2f%n",
                i.getInvoiceNo(), i.getStatus(), i.getServiceTotal(), i.getRestartFee(),
                i.getProviderCharges(), i.getSurcharge(), i.getTotalAmount(),
                i.getAmountPaid(), i.getOutstanding());
    }
}
