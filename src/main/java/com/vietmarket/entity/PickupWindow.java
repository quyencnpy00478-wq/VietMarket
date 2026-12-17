package com.vietmarket.entity;

public enum PickupWindow {
    MORNING("08:00 – 12:00"),
    AFTERNOON("13:00 – 17:00"),
    EVENING("17:00 – 20:00");

    private final String label;

    PickupWindow(String label) { this.label = label; }

    public String getLabel() { return label; }
}
