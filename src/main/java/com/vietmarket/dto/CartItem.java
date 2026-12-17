package com.vietmarket.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * Một dòng trong giỏ hàng.
 * Giỏ hàng lưu trong SESSION (không lưu DB) vì đây là dữ liệu tạm của phiên làm việc.
 */
@Getter
@AllArgsConstructor
public class CartItem {

    private Long productId;
    private String name;
    private String image;
    private BigDecimal price;
    private int quantity;
    private int stock;
    private Long sellerId;
    private String sellerName;

    /** Thành tiền = đơn giá × số lượng. */
    public BigDecimal getSubtotal() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }
}
