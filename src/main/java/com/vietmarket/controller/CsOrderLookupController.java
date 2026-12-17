package com.vietmarket.controller;

import com.vietmarket.entity.*;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.OrderRepository;
import com.vietmarket.service.CustomerCareService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * Tra cứu đơn hàng - CHỈ ĐỌC.
 *
 * Yêu cầu nghiệp vụ: "Không cho phép CSKH tự ý thay đổi giá, xóa đơn hoặc
 * chỉnh sửa thông tin quan trọng của đơn hàng." Vì vậy controller này
 * KHÔNG có bất kỳ @PostMapping nào.
 */
@Controller
@RequestMapping("/cs/orders")
@RequiredArgsConstructor
public class CsOrderLookupController {

    private final OrderRepository orderRepository;
    private final CustomerCareService customerCareService;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        OrderStatus st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = OrderStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                st = null;
            }
        }
        Page<Order> result = orderRepository.adminSearch(
                q == null || q.isBlank() ? null : q.trim(), st,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("orders", result);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("active", "orders");
        return "cs/orders/list";
    }

    /** Chi tiết đơn: người mua, người bán, sản phẩm, tổng tiền, thanh toán, vận chuyển. */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        model.addAttribute("order", order);
        model.addAttribute("buyerHistory", customerCareService.purchaseHistory(order.getBuyer().getId()));
        model.addAttribute("active", "orders");
        return "cs/orders/detail";
    }
}
