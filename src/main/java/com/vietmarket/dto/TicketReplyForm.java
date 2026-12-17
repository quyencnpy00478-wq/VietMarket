package com.vietmarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Form nhân viên CSKH trả lời / ghi chú nội bộ trong ticket. */
@Getter
@Setter
public class TicketReplyForm {

    @NotBlank(message = "Vui lòng nhập nội dung")
    @Size(max = 4000, message = "Nội dung tối đa 4000 ký tự")
    private String content;

    /** true = ghi chú nội bộ, khách không thấy. */
    private boolean internalNote = false;
}
