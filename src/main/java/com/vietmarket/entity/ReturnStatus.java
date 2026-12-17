package com.vietmarket.entity;

/** Trạng thái yêu cầu đổi/trả hàng. */
public enum ReturnStatus {
    PENDING("Chờ tiếp nhận", "info"),
    RECEIVED("Đã tiếp nhận", "primary"),
    APPROVED("Chấp nhận đổi trả", "success"),
    REJECTED("Từ chối", "danger"),
    RETURNING("Đang hoàn hàng", "warning"),
    COMPLETED("Hoàn tất", "success"),
    CANCELLED("Đã hủy", "dark");

    private final String label;
    private final String css;

    ReturnStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() {
        return label;
    }

    public String getCss() {
        return css;
    }

    public boolean isOpen() {
        return this == PENDING || this == RECEIVED || this == APPROVED || this == RETURNING;
    }
}
