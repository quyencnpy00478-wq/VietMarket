package com.vietmarket.entity;

/** Trạng thái khoản tiền người bán hoàn lại cho người mua. */
public enum RefundStatus {
    NONE("Không hoàn tiền", "secondary"),
    PENDING("Chờ người bán xử lý", "info"),
    APPROVED("Chờ người bán chuyển tiền", "warning"),
    PAID("Đã hoàn tiền", "success"),
    REJECTED("Từ chối hoàn", "danger");

    private final String label;
    private final String css;

    RefundStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() {
        return label;
    }

    public String getCss() {
        return css;
    }
}
