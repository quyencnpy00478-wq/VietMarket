package com.vietmarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Dữ liệu form QUÊN MẬT KHẨU. */
@Getter
@Setter
public class ForgotPasswordForm {

    @NotBlank(message = "Vui lòng nhập mã xác nhận từ email")
    @Size(max = 64)
    private String code;

    @NotBlank(message = "Vui lòng nhập mật khẩu mới")
    @Size(min = 8, max = 60, message = "Mật khẩu phải có ít nhất 8 ký tự")
    private String newPassword;

    @NotBlank(message = "Vui lòng xác nhận mật khẩu")
    private String confirmPassword;

    public boolean isPasswordConfirmed() {
        return newPassword != null && newPassword.equals(confirmPassword);
    }
}
