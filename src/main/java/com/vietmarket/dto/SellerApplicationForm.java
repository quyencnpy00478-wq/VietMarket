package com.vietmarket.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Biểu mẫu đăng ký trở thành người bán (3 nhóm thông tin: Người bán, Gian hàng, Sản phẩm dự kiến).
 */
@Getter
@Setter
public class SellerApplicationForm {

    // --- 1. Thông tin người bán ---
    @NotBlank(message = "Vui lòng nhập họ và tên người bán")
    @Size(min = 2, max = 120, message = "Họ và tên phải từ 2 đến 120 ký tự")
    @Pattern(regexp = "^[\\p{L}\\p{M} .’'-]*\\p{L}[\\p{L}\\p{M} .’'-]*$", message = "Họ tên phải có chữ cái và không chứa chữ số")
    private String sellerFullName;

    @NotBlank(message = "Vui lòng nhập email liên hệ")
    @Email(message = "Email không đúng định dạng (ví dụ: ten@domain.com)")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String sellerEmail;

    @NotBlank(message = "Vui lòng nhập số điện thoại liên hệ")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$",
             message = "Số điện thoại phải gồm 10-11 chữ số, bắt đầu bằng 0 hoặc +84")
    private String sellerPhone;

    @NotBlank(message = "Vui lòng nhập địa chỉ liên hệ")
    @Size(min = 5, max = 255, message = "Địa chỉ liên hệ phải từ 5 đến 255 ký tự")
    private String sellerAddress;

    // --- 2. Thông tin gian hàng ---
    @NotBlank(message = "Vui lòng nhập tên gian hàng")
    @Size(min = 2, max = 120, message = "Tên gian hàng phải từ 2 đến 120 ký tự")
    private String storeName;

    @NotBlank(message = "Vui lòng nhập mô tả ngắn về gian hàng")
    @Size(min = 10, max = 500, message = "Mô tả gian hàng phải từ 10 đến 500 ký tự")
    private String storeDescription;

    @NotBlank(message = "Vui lòng nhập địa chỉ kinh doanh hoặc địa chỉ lấy hàng")
    @Size(min = 5, max = 255, message = "Địa chỉ kinh doanh phải từ 5 đến 255 ký tự")
    private String businessAddress;

    /** Token chống bấm gửi trùng từ giao diện. */
    private String submissionToken;

    // --- 3. Sản phẩm dự kiến bán ---
    @NotEmpty(message = "Vui lòng khai báo ít nhất 1 sản phẩm dự kiến bán")
    @Valid
    private List<SellerApplicationProductForm> products = new ArrayList<>();
}

