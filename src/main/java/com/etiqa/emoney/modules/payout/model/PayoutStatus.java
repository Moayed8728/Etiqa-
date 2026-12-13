package com.etiqa.emoney.modules.payout.model;

public enum PayoutStatus {
    SUBMITTED("Submitted", "pending"),
    VERIFIED("Verified", "review"),
    APPROVED("Approved", "review"),
    PROCESSING("Processing", "review"),
    COMPLETED("Completed", "positive"),
    REJECTED("Rejected", "negative"),
    HIGH_RISK("High risk", "negative");

    private final String label;
    private final String tone;

    PayoutStatus(String label, String tone) {
        this.label = label;
        this.tone = tone;
    }

    public String getLabel() { return label; }
    public String getTone() { return tone; }
}
