package com.vietmarket.entity;

/**
 * Trạng thái hồ sơ đăng ký trở thành người bán.
 */
public enum SellerApplicationStatus {
    PENDING("Chờ duyệt"),
    APPROVED("Đã duyệt"),
    REJECTED("Từ chối");

    private final String label;

    SellerApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

