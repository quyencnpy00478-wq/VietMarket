package com.vietmarket.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** Dữ liệu form GỬI ĐỀ NGHỊ TRAO ĐỔI. */
@Getter
@Setter
public class ExchangeForm {

    @NotNull(message = "Không xác định được sản phẩm muốn trao đổi")
    private Long targetProductId;

    /** Sản phẩm của mình đem ra đổi (bắt buộc). */
    @NotNull(message = "Vui lòng chọn sản phẩm của bạn để trao đổi")
    private Long offeredProductId;

    /** Số tiền bù thêm, 0 nếu trao đổi ngang. */
    @DecimalMin(value = "0", message = "Số tiền bù không được âm")
    private java.math.BigDecimal cashDifference;

    @Size(max = 1000, message = "Lời nhắn tối đa 1000 ký tự")
    private String message;
}
