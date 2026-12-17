package com.vietmarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form ghi nhận khiếu nại / tranh chấp. */
@Getter
@Setter
public class ComplaintForm {

    @NotBlank(message = "Vui lòng nhập tiêu đề khiếu nại")
    @Size(min = 5, max = 200, message = "Tiêu đề phải từ 5 đến 200 ký tự")
    private String subject;

    @NotBlank(message = "Vui lòng nhập nội dung khiếu nại")
    @Size(min = 10, max = 4000, message = "Nội dung phải từ 10 đến 4000 ký tự")
    private String description;

    /** SELLER / BUYER / PRODUCT / PAYMENT / OTHER. */
    private String type = "OTHER";

    /** Email hoặc mã người bị khiếu nại (tùy chọn). */
    private String accusedEmail;

    private String orderCode;
}
