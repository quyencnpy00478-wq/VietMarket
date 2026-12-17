package com.vietmarket.entity;

/** Trạng thái yêu cầu trao đổi hàng hóa. */
public enum ExchangeStatus {
    PENDING("Chờ phản hồi"),
    NEGOTIATING("Đang thương lượng"),
    ACCEPTED("Đã chấp nhận"),
    REJECTED("Bị từ chối"),
    SHIPPING("Đang giao hàng"),
    COMPLETED("Hoàn tất"),
    CANCELLED("Đã hủy");

    private final String label;

    ExchangeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Chỉ hai bên mới được đổi trạng thái khi giao dịch còn sống. */
    public boolean isActive() {
        return this == PENDING || this == NEGOTIATING || this == ACCEPTED || this == SHIPPING;
    }
}
