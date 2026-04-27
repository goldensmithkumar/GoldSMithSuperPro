package com.alloymaster.goldsmithpro;

import java.util.List;

public class MixCalculatorLogic {

    /**
     * Calculate resulting purity from mixing multiple items.
     * Formula: resultCarat = Σ(carat_i × weight_i) / Σ(weight_i)
     *
     * @param items List of MixItem (up to 4)
     * @return double[2] = { resultCarat (2 decimals), totalWeight (3 decimals) }
     */
    public static double[] calculate(MixItem[] items) {
        double totalPureGold = 0;
        double totalWeight = 0;

        for (MixItem item : items) {
            if (item != null && !item.isEmpty()) {
                totalPureGold += item.carat * item.weight;
                totalWeight += item.weight;
            }
        }

        double resultCarat = totalWeight > 0.0001 ? totalPureGold / totalWeight : 0.0;
        return new double[] { round(resultCarat, 2), round(totalWeight, 6) };
    }

    private static double round(double value, int places) {
        if (places < 0)
            throw new IllegalArgumentException();
        long factor = (long) Math.pow(10, places);
        value = value * factor;
        long tmp = Math.round(value);
        return (double) tmp / factor;
    }
}
