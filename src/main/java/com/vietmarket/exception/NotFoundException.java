package com.vietmarket.exception;

/** Ném ra khi không tìm thấy dữ liệu (sản phẩm, đơn hàng...) -> trả về trang 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
