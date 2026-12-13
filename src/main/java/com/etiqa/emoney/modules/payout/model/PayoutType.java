package com.etiqa.emoney.modules.payout.model;

public enum PayoutType {
    REFUND("Refund"), CLAIM("Claim"), REWARD("Surplus / reward");

    private final String label;

    PayoutType(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}
