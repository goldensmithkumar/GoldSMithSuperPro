package com.alloymaster.goldsmithpro;

public class AlloyState {
    public double goldCarat = 99.99;
    public double goldWeight = 10.000;
    public double alloyCarat = 0.00;
    public double alloyWeight = 0.909;
    public double targetCarat = 91.66;
    public double totalWeight = 10.909;

    public AlloyState() {
    }

    public AlloyState(double gc, double gw, double ac, double aw, double tc, double tw) {
        this.goldCarat = gc;
        this.goldWeight = gw;
        this.alloyCarat = ac;
        this.alloyWeight = aw;
        this.targetCarat = tc;
        this.totalWeight = tw;
    }

    public AlloyState copy() {
        return new AlloyState(goldCarat, goldWeight, alloyCarat, alloyWeight, targetCarat, totalWeight);
    }
}
