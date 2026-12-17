package com.vietmarket.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Thông tin từng sản phẩm dự kiến bán trong hồ sơ đăng ký người bán.
 */
@Getter
@Setter
public class SellerApplicationProductForm {

    @NotBlank(message = "Vui lòng nhập tên sản phẩm")
    @Size(min = 2, max = 150, message = "Tên sản phẩm phải từ 2 đến 150 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    @NotBlank(message = "Vui lòng nhập mô tả sản phẩm")
    @Size(min = 10, max = 1500, message = "Mô tả sản phẩm phải từ 10 đến 1500 ký tự")
    private String description;

    @NotNull(message = "Vui lòng nhập giá dự kiến")
    @DecimalMin(value = "1000", message = "Giá dự kiến tối thiểu là 1.000đ")
    @DecimalMax(value = "1000000000", message = "Giá dự kiến vượt quá giới hạn 1.000.000.000đ")
    private BigDecimal price;

    @NotNull(message = "Vui lòng nhập số lượng dự kiến")
    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    @Max(value = 100000, message = "Số lượng tối đa là 100.000")
    private Integer quantity;

    /** Giữ lại URL ảnh đã tải lên trước đó (khi chỉnh sửa hoặc lỗi validate ở trường khác). */
    @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
    private String existingImageUrl;
}

