package com.vietmarket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Form tạo yêu cầu đổi trả. */
@Getter
@Setter
public class ReturnForm {

    @NotBlank(message = "Vui lòng nhập mã đơn hàng")
    private String orderCode;

    @NotBlank(message = "Vui lòng nhập lý do đổi trả")
    @Size(min = 5, max = 200, message = "Lý do phải từ 5 đến 200 ký tự")
    private String reason;

    @Size(max = 4000, message = "Mô tả tối đa 4000 ký tự")
    private String description;

    /** Số tiền đề nghị hoàn (tùy chọn) - chỉ ĐỀ XUẤT, không tự chi. */
    @DecimalMin(value = "0", message = "Số tiền hoàn không được âm")
    private BigDecimal refundAmount;

    private Integer quantity = 1;
}
