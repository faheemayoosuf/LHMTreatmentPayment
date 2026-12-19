package com.lhm.billing;

/** Small helper for money amounts. */
public final class Money {
    public static final double EPSILON = 0.005;

    private Money() { }

    /** Rounds to 2 decimal places. */
    public static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static boolean isZero(double value) {
        return Math.abs(value) < EPSILON;
    }
}
