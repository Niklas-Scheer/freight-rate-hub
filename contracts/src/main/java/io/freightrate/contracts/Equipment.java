package io.freightrate.contracts;

public enum Equipment {
    DRY_20(1), DRY_40(2), HIGH_CUBE_40(2);
    private final int teu;
    Equipment(int teu) { this.teu = teu; }
    public int teu() { return teu; }
}
