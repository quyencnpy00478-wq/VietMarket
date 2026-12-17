package com.vietmarket.controller;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class StorefrontInformationController {
    @GetMapping("/information/{topic}")
    public String information(@PathVariable String topic, Model model) {
        String title = switch (topic) {
            case "about" -> "Giới thiệu VietMarket";
            case "privacy" -> "Chính sách bảo mật";
            case "terms" -> "Điều khoản sử dụng";
            case "disputes" -> "Giải quyết tranh chấp";
            case "payments" -> "Phương thức thanh toán";
            case "shipping" -> "Vận chuyển";
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };
        model.addAttribute("title", title);
        model.addAttribute("topic", topic);
        return "storefront-information";
    }
}
