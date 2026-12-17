package com.vietmarket.controller;

import com.vietmarket.entity.OrderStatus;
import com.vietmarket.repository.OrderDetailRepository;
import com.vietmarket.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class AdminReportController {
    private final OrderDetailRepository details;
    private final OrderRepository orders;
    @GetMapping("/admin/report")
    public String reports(Model model) {
        model.addAttribute("categories", details.categoryReport(OrderStatus.COMPLETED));
        model.addAttribute("buyers", orders.buyerReport(OrderStatus.COMPLETED, PageRequest.of(0, 10)));
        model.addAttribute("sellers", orders.sellerReport(OrderStatus.COMPLETED, PageRequest.of(0, 10)));
        return "admin/reports";
    }
}
