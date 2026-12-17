package com.vietmarket.exception;

/** Ném ra khi người dùng làm thao tác không hợp lệ về nghiệp vụ (hết hàng, sai trạng thái...). */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
