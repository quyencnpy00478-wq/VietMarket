package com.vietmarket.entity;

/**
 * Trạng thái yêu cầu hỗ trợ (ticket) - dùng đúng 8 trạng thái theo quy định nghiệp vụ CSKH.
 * Luồng điển hình:
 * NEW -> ASSIGNED -> IN_PROGRESS -> (WAITING_CUSTOMER | WAITING_SELLER | ESCALATED) -> RESOLVED -> CLOSED
 */
public enum TicketStatus {
    NEW("Mới tạo", "info"),
    ASSIGNED("Đã phân công", "primary"),
    IN_PROGRESS("Đang xử lý", "warning"),
    WAITING_CUSTOMER("Chờ khách hàng", "secondary"),
    WAITING_SELLER("Chờ người bán", "secondary"),
    ESCALATED("Chuyển Admin", "danger"),
    RESOLVED("Đã giải quyết", "success"),
    CLOSED("Đã đóng", "dark");

    private final String label;
    private final String css;

    TicketStatus(String label, String css) {
        this.label = label;
        this.css = css;
    }

    public String getLabel() {
        return label;
    }

    /** Lớp màu Bootstrap dùng cho badge trên giao diện. */
    public String getCss() {
        return css;
    }

    /** Ticket còn đang mở (chưa kết thúc) - dùng để tính "quá hạn", "đang xử lý". */
    public boolean isOpen() {
        return this != RESOLVED && this != CLOSED;
    }

    /** Đã xử lý xong - dùng để tính tỷ lệ xử lý thành công. */
    public boolean isFinished() {
        return this == RESOLVED || this == CLOSED;
    }
}
