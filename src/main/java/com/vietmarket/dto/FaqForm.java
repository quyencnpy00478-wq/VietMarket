package com.vietmarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form thêm/sửa FAQ. */
@Getter
@Setter
public class FaqForm {

    @NotBlank(message = "Vui lòng nhập câu hỏi")
    @Size(min = 5, max = 300, message = "Câu hỏi phải từ 5 đến 300 ký tự")
    private String question;

    @NotBlank(message = "Vui lòng nhập câu trả lời")
    @Size(min = 5, max = 4000, message = "Câu trả lời phải từ 5 đến 4000 ký tự")
    private String answer;

    @Size(max = 80, message = "Nhóm tối đa 80 ký tự")
    private String category;

    private Integer sortOrder = 0;

    private boolean active = true;
}
