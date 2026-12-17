package com.vietmarket.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** Dữ liệu form THANH TOÁN / ĐẶT HÀNG. */
@Getter
@Setter
public class CheckoutForm {

    @NotBlank(message = "Vui lòng nhập họ tên người nhận")
    @Size(min = 2, max = 100, message = "Họ tên phải từ 2 đến 100 ký tự")
    private String receiverName;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String receiverPhone;

    @NotBlank(message = "Vui lòng chọn tỉnh/thành phố")
    private String province;

    @NotBlank(message = "Vui lòng chọn phường, xã hoặc đặc khu")
    private String ward;

    @NotBlank(message = "Vui lòng nhập địa chỉ chi tiết")
    @Size(min = 5, max = 300, message = "Địa chỉ phải từ 5 đến 300 ký tự")
    private String address;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;

    @NotBlank(message = "Vui lòng chọn phương thức thanh toán")
    private String paymentMethod = "COD";

    /** Lưu địa chỉ này vào sổ địa chỉ cho lần sau. */
    private boolean saveAddress = false;
}
