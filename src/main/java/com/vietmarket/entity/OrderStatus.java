package com.vietmarket.entity;

/** Trạng thái đơn hàng, đi theo thứ tự: PENDING -> CONFIRMED -> SHIPPING -> DELIVERED -> COMPLETED. */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    SHIPPING("Đang giao"),
    DELIVERED("Đã giao"),
    COMPLETED("Hoàn tất"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Chỉ được hủy khi đơn chưa giao cho đơn vị vận chuyển. */
    public boolean canCancel() {
        return this == PENDING || this == CONFIRMED;
    }
}
