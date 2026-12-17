package com.vietmarket.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Dữ liệu form ĐĂNG BÁN / SỬA SẢN PHẨM.
 * Giá dùng BigDecimal (không dùng double) để tránh sai số tiền tệ.
 */
@Getter
@Setter
public class ProductForm {

    /** null = tạo mới, có giá trị = đang sửa sản phẩm đó. */
    private Long id;

    @NotBlank(message = "Vui lòng nhập tên sản phẩm")
    @Size(min = 5, max = 200, message = "Tên sản phẩm phải từ 5 đến 200 ký tự")
    private String name;

    @NotBlank(message = "Vui lòng nhập mô tả sản phẩm")
    @Size(min = 20, max = 5000, message = "Mô tả phải từ 20 đến 5000 ký tự")
    private String description;

    @NotNull(message = "Vui lòng nhập giá")
    @DecimalMin(value = "0", message = "Giá không được âm")
    @DecimalMax(value = "999999999999", message = "Giá quá lớn")
    private BigDecimal price;

    @DecimalMin(value = "0", message = "Giá gốc không được âm")
    private BigDecimal originalPrice;

    @NotNull(message = "Vui lòng nhập số lượng")
    @Min(value = 1, message = "Số lượng phải ít nhất là 1")
    @Max(value = 10000, message = "Số lượng tối đa 10000")
    private Integer quantity = 1;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    @NotBlank(message = "Vui lòng chọn tình trạng sản phẩm")
    private String condition;

    @NotBlank(message = "Vui lòng chọn hình thức giao dịch")
    private String tradeType;

    @NotBlank(message = "Vui lòng chọn tỉnh/thành phố")
    private String province;

    @Size(max = 150)
    private String ward;

    /** Danh sách URL ảnh, mỗi dòng một URL (hoặc đường dẫn /uploads/...). */
    private String imageUrls;
}
