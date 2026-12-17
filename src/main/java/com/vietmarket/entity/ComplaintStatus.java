package com.vietmarket.entity;

/** Trạng thái khiếu nại / tranh chấp. */
public enum ComplaintStatus {
    NEW("Mới tiếp nhận", "info"),
    COLLECTING("Đang thu thập chứng cứ", "primary"),
    PROCESSING("Đang giải quyết", "warning"),
    PROPOSED("Đã đề xuất phương án", "secondary"),
    ESCALATED("Đã chuyển Admin", "danger"),
    RESOLVED("Đã giải quyết", "success"),
    CLOSED("Đã đóng", "dark");

    private final String label;
    private final String css;

    ComplaintStatus(String label, String css) {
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
        return this != RESOLVED && this != CLOSED;
    }
}
