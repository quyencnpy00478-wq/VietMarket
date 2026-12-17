package com.vietmarket.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Dữ liệu form CẬP NHẬT HỒ SƠ CÁ NHÂN. */
@Getter
@Setter
public class ProfileForm {

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(min = 2, max = 100, message = "Họ tên phải từ 2 đến 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không đúng định dạng")
    private String email;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @Size(max = 100)
    private String province;

    /** Giới thiệu bản thân / mô tả cửa hàng (tuỳ chọn, tối đa 1000 ký tự). */
    @Size(max = 1000, message = "Giới thiệu tối đa 1000 ký tự")
    private String bio;

    /** Để trống nếu không đổi mật khẩu. */
    @Size(max = 60)
    private String newPassword;

    private String confirmPassword;
}
