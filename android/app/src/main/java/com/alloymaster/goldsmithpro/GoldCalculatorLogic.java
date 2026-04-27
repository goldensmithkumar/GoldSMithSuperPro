package com.alloymaster.goldsmithpro;

import java.util.Arrays;
import java.util.List;

public class GoldCalculatorLogic {

    private static final int CARAT_PRECISION = 2;
    private static final int WEIGHT_PRECISION = 6;

    public static AlloyState calculate(String field, double val, AlloyState current, String lastManualWeightField,
            String activeField, boolean isMerchantMode) {
        AlloyState s = current.copy();

        // Update the value of the changed field
        switch (field) {
            case "goldCarat":
                s.goldCarat = val;
                break;
            case "goldWeight":
                s.goldWeight = val;
                break;
            case "alloyCarat":
                s.alloyCarat = val;
                break;
            case "alloyWeight":
                s.alloyWeight = val;
                break;
            case "targetCarat":
                s.targetCarat = val;
                break;
            case "totalWeight":
                s.totalWeight = val;
                break;
        }

        // Logic from React
        if (s.goldCarat >= s.targetCarat) {
            s.alloyCarat = 0.00;
        } else {
            // Enriching
            if (s.alloyCarat <= s.targetCarat && !field.equals("alloyCarat")) {
                s.alloyCarat = 99.99;
            }
        }

        double gc = s.goldCarat;
        double ac = s.alloyCarat;
        double tc = s.targetCarat;

        // MERCHANT MODE - WASTAGE LOGIC (Auto Driver = Total Weight)
        if (isMerchantMode) {
            if (gc > 0) {
                double gw = (s.totalWeight * tc) / gc;
                s.goldWeight = round(gw, WEIGHT_PRECISION);
                s.alloyWeight = 0; // Inactive
            }
            return s;
        }

        boolean isPossible = (tc >= Math.min(gc, ac)) && (tc <= Math.max(gc, ac));

        if (!isPossible || Math.abs(tc - ac) < 0.0001) {
            // Edge case or impossible
            s.alloyWeight = 0;
            s.totalWeight = s.goldWeight;
            return s;
        }

        List<String> caratFields = Arrays.asList("goldCarat", "alloyCarat", "targetCarat");

        // Case 1: Gold Weight Driven
        if (field.equals("goldWeight") || (caratFields.contains(field) && "goldWeight".equals(lastManualWeightField))) {
            double aw = (s.goldWeight * (gc - tc)) / (tc - ac);
            double tw = s.goldWeight + aw;
            s.alloyWeight = round(aw, WEIGHT_PRECISION);
            s.totalWeight = round(tw, WEIGHT_PRECISION);
            return s;
        }

        // Case 2: Alloy Weight Driven
        if (field.equals("alloyWeight")
                || (caratFields.contains(field) && "alloyWeight".equals(lastManualWeightField))) {
            double gw = (s.alloyWeight * (tc - ac)) / (gc - tc);
            double tw = gw + s.alloyWeight;
            s.goldWeight = round(gw, WEIGHT_PRECISION);
            s.totalWeight = round(tw, WEIGHT_PRECISION);
            return s;
        }

        // Case 3: Total Weight Driven
        if (field.equals("totalWeight")
                || (caratFields.contains(field) && "totalWeight".equals(lastManualWeightField))) {
            double denominator = (gc - ac);
            if (Math.abs(denominator) < 0.0001)
                return s;

            double gw = (s.totalWeight * (tc - ac)) / denominator;
            double aw = s.totalWeight - gw;

            s.goldWeight = round(gw, WEIGHT_PRECISION);
            s.alloyWeight = round(aw, WEIGHT_PRECISION);
            return s;
        }

        return s;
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
