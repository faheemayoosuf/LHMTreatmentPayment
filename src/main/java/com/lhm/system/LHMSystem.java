package com.lhm.system;

import com.lhm.billing.ChargeType;
import com.lhm.billing.Invoice;
import com.lhm.billing.InvoiceStatus;
import com.lhm.billing.Money;
import com.lhm.insurance.InsurancePolicy;
import com.lhm.ocl.OclConstraints;
import com.lhm.payment.ClientPaymentProcessor;
import com.lhm.payment.ExternalServiceTreatmentPayment;
import com.lhm.payment.InsurancePaymentProcessor;
import com.lhm.payment.Payment;
import com.lhm.payment.PaymentMethod;
import com.lhm.payment.PaymentProcessor;
import com.lhm.payment.PaymentStatus;
import com.lhm.payment.RestartedTreatmentPayment;
import com.lhm.payment.StandardTreatmentPayment;
import com.lhm.treatment.Client;
import com.lhm.treatment.Service;
import com.lhm.treatment.TreatmentCourse;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * System class for the Pay for Treatment use case.
 * Its public methods match the use cases of Assignment 1.
 * It manages clients and treatment courses (aggregation) and calls the OCL checks.
 */
public class LHMSystem {

    /** Fixed fee for restarting a treatment. */
    public static final double RESTART_FEE = 50.00;

    private final Map<String, Client> clients = new LinkedHashMap<>();
    private final Map<String, TreatmentCourse> treatments = new LinkedHashMap<>();
    private final Map<String, Client> clientByTreatment = new HashMap<>();
    private final Map<String, Invoice> invoiceByTreatment = new HashMap<>();
    private final Map<String, Invoice> invoiceByNumber = new HashMap<>();
    private final Map<String, Payment> payments = new LinkedHashMap<>();
    private final List<String> receipts = new ArrayList<>();

    private int invoiceCounter = 1000;
    private int paymentCounter = 5000;
    private int claimCounter = 9000;
    private PrintStream out = System.out;

    // ------------------------------------------------------------ registration

    public void registerClient(Client client) {
        clients.put(client.getClientId(), client);
    }

    public void registerTreatment(Client client, TreatmentCourse course) {
        if (!clients.containsKey(client.getClientId())) {
            throw new IllegalArgumentException("Unknown client " + client.getClientId());
        }
        OclConstraints.checkTreatmentCourse(course);
        client.addTreatment(course);
        treatments.put(course.getTreatmentId(), course);
        clientByTreatment.put(course.getTreatmentId(), client);
    }

    // ------------------------------------------------------- the use case methods

    /** Main scenario of Pay for Treatment. Returns the last payment made. */
    public Payment payForTreatment(String treatmentId, PaymentMethod method) {
        TreatmentCourse course = findTreatment(treatmentId);
        OclConstraints.requireTreatmentCompleted(course);
        OclConstraints.requireNoExistingInvoice(invoiceByTreatment.get(treatmentId));

        calculateFinalCost(treatmentId);                                   // step 4: calculate the final cost

        Invoice invoice = new Invoice("INV-" + (++invoiceCounter), treatmentId,
                course.calculateServiceTotal());
        invoice.generate();
        invoiceByTreatment.put(treatmentId, invoice);
        invoiceByNumber.put(invoice.getInvoiceNo(), invoice);

        if (course.isRestarted()) {                                        // restart fee (flow 4.1)
            addRestartFee(treatmentId);
        }
        if (course.hasExternalServices()) {                                // provider charges (flow 4.2)
            addExternalProviderCharges(treatmentId);
        }

        InsurancePolicy policy = null;
        if (method == PaymentMethod.INSURANCE) {                           // insurance (flow 6.1)
            InsurancePolicy candidate = clientByTreatment.get(treatmentId).getInsurancePolicy();
            if (candidate != null && verifyInsurancePolicy(candidate.getPolicyNo())) {
                policy = candidate;
                double rate = policy.getSurcharge(course.getTreatmentType());
                invoice.addCharge(ChargeType.SURCHARGE, invoice.getServiceTotal() * rate);
            } else {                                                       // invalid policy (flow 6.2)
                out.println("Policy missing, invalid or expired - offering payment by client instead.");
            }
        }

        Payment last = null;
        if (policy != null) {
            double insurerPortion = Math.min(invoice.getOutstanding(), policy.getCoverage());
            if (insurerPortion > Money.EPSILON) {
                last = settlePayment(invoice.getInvoiceNo(), insurerPortion, PaymentMethod.INSURANCE);
            }
            if (last != null && last.getStatus() == PaymentStatus.DECLINED) {
                out.println("Insurance claim declined.");
                return last;
            }
        }
        if (invoice.getOutstanding() > Money.EPSILON) {                    // client pays the invoice or the balance
            last = settlePayment(invoice.getInvoiceNo(), invoice.getOutstanding(), PaymentMethod.CLIENT);
        }

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            issueReceipt(last.getPaymentId());                             // step 9: receipt
        } else {                                                           // declined (flow 7.1)
            out.println("Payment declined - invoice " + invoice.getInvoiceNo() + " stays unpaid.");
        }
        return last;
    }

    /** Final cost = services + restart fee + provider charges. The surcharge is added later. */
    public double calculateFinalCost(String treatmentId) {
        TreatmentCourse course = findTreatment(treatmentId);
        OclConstraints.requireTreatmentCompleted(course);
        OclConstraints.requireServicesPresent(course);
        for (Service s : course.getServices()) {
            OclConstraints.checkService(s);
        }
        double serviceTotal = course.calculateServiceTotal();
        double fees = (course.isRestarted() ? RESTART_FEE : 0) + course.calculateExternalCharges();
        double result = Money.round(serviceTotal + fees);
        course.setFinalCost(result);
        OclConstraints.ensureFinalCostCoversServices(result, course);
        return result;
    }

    public void addRestartFee(String treatmentId) {
        TreatmentCourse course = findTreatment(treatmentId);
        Invoice invoice = findInvoiceOf(treatmentId);
        OclConstraints.requireRestarted(course);
        OclConstraints.requireNoRestartFeeYet(invoice);
        invoice.addCharge(ChargeType.RESTART_FEE, RESTART_FEE);
        OclConstraints.ensureRestartFeeAdded(invoice, RESTART_FEE);
        OclConstraints.checkInvoice(invoice);
    }

    public void addExternalProviderCharges(String treatmentId) {
        TreatmentCourse course = findTreatment(treatmentId);
        Invoice invoice = findInvoiceOf(treatmentId);
        OclConstraints.requireExternalServices(course);
        OclConstraints.requireNoProviderChargesYet(invoice);
        invoice.addCharge(ChargeType.PROVIDER_CHARGES, course.calculateExternalCharges());
        OclConstraints.ensureProviderChargesMatch(invoice, course);
        OclConstraints.checkInvoice(invoice);
    }

    /** True if the policy exists, belongs to its insurer and has not expired. */
    public boolean verifyInsurancePolicy(String policyNo) {
        for (Client client : clients.values()) {
            InsurancePolicy policy = client.findPolicy(policyNo);
            if (policy != null) {
                OclConstraints.checkPolicy(policy);
                return policy.getInsurer().verifyPolicy(policyNo) && policy.isValid();
            }
        }
        return false;
    }

    /** Creates the right payment type, adds the right processor and processes it (Bridge pattern). */
    public Payment settlePayment(String invoiceNo, double amount, PaymentMethod method) {
        Invoice invoice = invoiceByNumber.get(invoiceNo);
        if (invoice == null) {
            throw new IllegalArgumentException("Unknown invoice " + invoiceNo);
        }
        double value = Money.round(amount);
        OclConstraints.requirePayableAmount(invoice, value);

        TreatmentCourse course = findTreatment(invoice.getTreatmentId());
        Client client = clientByTreatment.get(course.getTreatmentId());
        String paymentId = "PAY-" + (++paymentCounter);

        Payment payment = createPayment(course, invoice, paymentId, value);
        OclConstraints.checkPayment(payment);
        payment.setProcessor(createProcessor(method, client));
        boolean approved = payment.process();
        if (approved && method == PaymentMethod.CLIENT) {
            client.debit(value);          // reduce the client's balance
        }
        payments.put(paymentId, payment);
        OclConstraints.checkInvoice(invoice);
        return payment;
    }

    public void issueReceipt(String paymentId) {
        Payment payment = payments.get(paymentId);
        if (payment == null) {
            throw new IllegalArgumentException("Unknown payment " + paymentId);
        }
        OclConstraints.requireApproved(payment);
        Invoice invoice = payment.getInvoice();
        Client client = clientByTreatment.get(invoice.getTreatmentId());
        String receipt = String.format("RECEIPT %s | invoice %s | treatment %s | paid %.2f | %s",
                paymentId, invoice.getInvoiceNo(), invoice.getTreatmentId(),
                invoice.getAmountPaid(), invoice.getStatus());
        receipts.add(receipt);
        out.println(receipt);
        out.println("Notification sent to " + client.getName() + " (" + client.getContactDetails() + ")");
    }

    // ---------------------------------------------------------------- helpers

    /** The treatment type decides which payment class is used. */
    private Payment createPayment(TreatmentCourse course, Invoice invoice, String id, double amount) {
        if (course.isRestarted()) {
            return new RestartedTreatmentPayment(id, invoice, amount);
        }
        if (course.hasExternalServices()) {
            return new ExternalServiceTreatmentPayment(id, invoice, amount);
        }
        return new StandardTreatmentPayment(id, invoice, amount);
    }

    /** The payment method decides which processor is used. */
    private PaymentProcessor createProcessor(PaymentMethod method, Client client) {
        if (method == PaymentMethod.INSURANCE) {
            InsurancePolicy policy = client.getInsurancePolicy();
            OclConstraints.requireValidPolicy(policy);
            return new InsurancePaymentProcessor("CLM-" + (++claimCounter), policy.getInsurer());
        }
        return new ClientPaymentProcessor("CARD", client.getAccountBalance());
    }

    private TreatmentCourse findTreatment(String treatmentId) {
        TreatmentCourse course = treatments.get(treatmentId);
        if (course == null) {
            throw new IllegalArgumentException("Unknown treatment " + treatmentId);
        }
        return course;
    }

    private Invoice findInvoiceOf(String treatmentId) {
        Invoice invoice = invoiceByTreatment.get(treatmentId);
        if (invoice == null) {
            throw new IllegalStateException("Treatment " + treatmentId + " has no invoice yet");
        }
        return invoice;
    }

    /** Lets the tests turn off the console output. */
    public void setOutput(PrintStream out) { this.out = out; }

    public Invoice getInvoiceOf(String treatmentId) { return invoiceByTreatment.get(treatmentId); }
    public Payment getPayment(String paymentId) { return payments.get(paymentId); }
    public List<Payment> getPayments() { return Collections.unmodifiableList(new ArrayList<>(payments.values())); }
    public List<String> getReceipts() { return Collections.unmodifiableList(receipts); }
    public Client getClient(String clientId) { return clients.get(clientId); }
}
