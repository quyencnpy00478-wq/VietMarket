package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bảng ticket_categories: 10 loại yêu cầu hỗ trợ
 * (tư vấn sản phẩm, hỏi đơn hàng, không nhận được hàng, sản phẩm lỗi,
 *  thanh toán thất bại, đổi trả, hoàn tiền, khiếu nại người bán,
 *  vấn đề tài khoản, góp ý dịch vụ).
 */
@Entity
@Table(name = "ticket_categories")
@Getter
@Setter
@NoArgsConstructor
public class TicketCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã kỹ thuật, ví dụ PRODUCT_ADVICE. */
    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private boolean active = true;
}
