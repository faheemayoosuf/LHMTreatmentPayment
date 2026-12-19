package com.lhm.ocl;

/** Thrown when an OCL rule is broken. */
public class ConstraintViolationException extends RuntimeException {
    private final String rule;

    public ConstraintViolationException(String rule, String message) {
        super("[" + rule + "] " + message);
        this.rule = rule;
    }

    /** Name of the broken rule, e.g. "TreatmentCompleted". */
    public String getRule() {
        return rule;
    }
}
