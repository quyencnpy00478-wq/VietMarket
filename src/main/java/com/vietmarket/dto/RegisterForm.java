package com.vietmarket.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Dữ liệu form ĐĂNG KÝ.
 * Các annotation @NotBlank/@Email/@Size được Spring Validation kiểm tra tự động;
 * nếu sai, BindingResult.hasErrors() = true và ta hiển thị lại form kèm lỗi.
 */
@Getter
@Setter
public class RegisterForm {

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(min = 2, max = 100, message = "Họ tên phải từ 2 đến 100 ký tự")
    @Pattern(regexp = "^[\\p{L}\\p{M} .’'-]*\\p{L}[\\p{L}\\p{M} .’'-]*$", message = "Họ tên phải có chữ cái và không chứa chữ số")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 150, message = "Email quá dài")
    private String email;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ (ví dụ 0912345678)")
    private String phone;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = 8, max = 60, message = "Mật khẩu phải có ít nhất 8 ký tự")
    private String password;

    @NotBlank(message = "Vui lòng xác nhận mật khẩu")
    private String confirmPassword;

    @Size(max = 100)
    private String province;

    /** Kiểm tra hai ô mật khẩu có khớp nhau không. */
    public boolean isPasswordConfirmed() {
        return password != null && password.equals(confirmPassword);
    }
}
