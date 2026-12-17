package com.vietmarket.entity;

/** Tình trạng sản phẩm (dùng cho cả mua bán và trao đổi). */
public enum ProductCondition {
    NEW("Mới 100%"),
    LIKE_NEW("Như mới"),
    GOOD("Tốt"),
    FAIR("Đã qua sử dụng");

    private final String label;

    ProductCondition(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
