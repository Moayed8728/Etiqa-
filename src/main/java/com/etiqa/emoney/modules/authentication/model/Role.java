package com.etiqa.emoney.modules.authentication.model;

public enum Role {
    CUSTOMER("Customer"), FINANCE("Claims / Finance");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}
