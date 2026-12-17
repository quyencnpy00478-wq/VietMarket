package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bảng exchange_items: từng món hàng nằm trong một yêu cầu trao đổi.
 * side = OFFERED (bên đem đổi) hoặc TARGET (bên muốn lấy).
 * Thiết kế này cho phép trao đổi nhiều món cùng lúc.
 */
@Entity
@Table(name = "exchange_items")
@Getter
@Setter
@NoArgsConstructor
public class ExchangeItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exchange_request_id", nullable = false)
    private ExchangeRequest exchangeRequest;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    /** OFFERED hoặc TARGET */
    @Column(nullable = false, length = 20)
    private String side;

    @Column(length = 300)
    private String note;

    public ExchangeItem(ExchangeRequest request, Product product, String side, String note) {
        this.exchangeRequest = request;
        this.product = product;
        this.side = side;
        this.note = note;
    }
}
