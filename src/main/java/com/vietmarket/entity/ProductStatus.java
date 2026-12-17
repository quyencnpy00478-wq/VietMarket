package com.vietmarket.entity;

/** Trạng thái sản phẩm. */
public enum ProductStatus {
    PENDING("Chờ duyệt"),
    REJECTED("Bị từ chối"),
    AVAILABLE("Còn hàng"),
    SOLD("Đã bán"),
    EXCHANGING("Đang trao đổi"),
    HIDDEN("Đã ẩn");

    private final String label;

    ProductStatus(String label) {
        this.label = label;
    }

    public boolean isPublic() {
        return this == AVAILABLE || this == SOLD || this == EXCHANGING;
    }

    public String getLabel() {
        return label;
    }
}
