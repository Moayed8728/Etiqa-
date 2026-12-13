package com.etiqa.emoney.modules.compliance.model;

public enum ScreeningOutcome {
    COMPLIANT("Compliant", "positive"), HIGH_RISK("High risk", "negative");

    private final String label;
    private final String tone;

    ScreeningOutcome(String label, String tone) {
        this.label = label;
        this.tone = tone;
    }

    public String getLabel() { return label; }
    public String getTone() { return tone; }
}
