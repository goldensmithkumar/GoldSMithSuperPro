package com.alloymaster.goldsmithpro;

public class MixItem {
    public double carat = 0.00;
    public double weight = 0.000;

    public MixItem() {
    }

    public MixItem(double carat, double weight) {
        this.carat = carat;
        this.weight = weight;
    }

    public MixItem copy() {
        return new MixItem(carat, weight);
    }

    public boolean isEmpty() {
        return weight <= 0.0001;
    }
}
