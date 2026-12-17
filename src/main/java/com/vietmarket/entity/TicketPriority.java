package com.vietmarket.entity;

/** Mức độ ưu tiên của yêu cầu hỗ trợ. */
public enum TicketPriority {
    LOW("Thấp", "secondary", 72),
    NORMAL("Bình thường", "info", 48),
    HIGH("Cao", "warning", 24),
    URGENT("Khẩn cấp", "danger", 4);

    private final String label;
    private final String css;
    /** Thời hạn xử lý (giờ) - dùng để tính ticket quá hạn. */
    private final int slaHours;

    TicketPriority(String label, String css, int slaHours) {
        this.label = label;
        this.css = css;
        this.slaHours = slaHours;
    }

    public String getLabel() {
        return label;
    }

    public String getCss() {
        return css;
    }

    public int getSlaHours() {
        return slaHours;
    }
}
