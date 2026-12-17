package com.vietmarket.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** Dữ liệu form ĐÁNH GIÁ người bán sau giao dịch. */
@Getter
@Setter
public class ReviewForm {

    @NotNull(message = "Thiếu thông tin đơn hàng")
    private Long orderId;

    @NotNull(message = "Vui lòng chọn số sao")
    @Min(value = 1, message = "Đánh giá tối thiểu 1 sao")
    @Max(value = 5, message = "Đánh giá tối đa 5 sao")
    private Integer rating;

    @Size(max = 1000, message = "Nhận xét tối đa 1000 ký tự")
    private String comment;
}
