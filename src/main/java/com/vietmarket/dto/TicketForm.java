package com.vietmarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form tạo yêu cầu hỗ trợ mới (dùng cho CSKH tạo hộ khách hoặc khách tự gửi). */
@Getter
@Setter
public class TicketForm {

    @NotBlank(message = "Vui lòng chọn loại yêu cầu")
    private String categoryCode;

    @NotBlank(message = "Vui lòng nhập tiêu đề")
    @Size(min = 5, max = 200, message = "Tiêu đề phải từ 5 đến 200 ký tự")
    private String subject;

    @Size(max = 4000, message = "Nội dung tối đa 4000 ký tự")
    private String description;

    /** Mã đơn hàng liên quan (tùy chọn). */
    private String orderCode;

    private Long customerId;

    /** LOW / NORMAL / HIGH / URGENT. */
    private String priority = "NORMAL";
}
