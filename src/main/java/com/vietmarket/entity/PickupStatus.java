package com.vietmarket.entity;

public enum PickupStatus {
    WAITING_BOOKING("Chờ khách chọn lịch"),
    BOOKED("Chờ CSKH xác nhận lịch"),
    SCHEDULED("Đã hẹn lấy hàng"),
    COLLECTED("Đã lấy hàng, đang chuyển về người bán"),
    RECEIVED("Người bán đã nhận lại hàng");

    private final String label;

    PickupStatus(String label) { this.label = label; }

    public String getLabel() { return label; }
}
