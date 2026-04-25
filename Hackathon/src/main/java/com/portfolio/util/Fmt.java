package com.portfolio.util;

import java.text.NumberFormat;
import java.util.Locale;

public class Fmt {
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(Locale.US);
    private static final NumberFormat NUMBER   = NumberFormat.getNumberInstance(Locale.US);

    public static String currency(double v) {
        return CURRENCY.format(v);
    }

    public static String pct(double v) {
        return String.format("%+.2f%%", v);
    }

    public static String pctNeutral(double v) {
        return String.format("%.2f%%", v);
    }

    public static String shares(double v) {
        if (v == Math.floor(v)) return String.valueOf((long) v);
        return String.format("%.4f", v);
    }

    public static String number(long v) {
        return NUMBER.format(v);
    }

    /** Returns "gain" CSS class name for use in styling. */
    public static String gainStyle(double v) {
        return v > 0 ? "gain" : (v < 0 ? "loss" : "neutral");
    }
}
