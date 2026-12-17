package com.vietmarket.entity;

/** Hình thức giao dịch của sản phẩm. */
public enum TradeType {
    SALE("Bán"),
    EXCHANGE("Trao đổi"),
    BOTH("Bán hoặc trao đổi");

    private final String label;

    TradeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
