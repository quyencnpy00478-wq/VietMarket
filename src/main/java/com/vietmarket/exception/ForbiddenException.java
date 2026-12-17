package com.vietmarket.exception;

/** Ném ra khi người dùng cố thao tác trên dữ liệu không thuộc quyền sở hữu -> 403. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
