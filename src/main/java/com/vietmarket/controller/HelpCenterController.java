package com.vietmarket.controller;

import com.vietmarket.service.FaqService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;

@Controller
@RequiredArgsConstructor
public class HelpCenterController {
    private final FaqService faqService;

    @GetMapping("/help")
    public String help(@RequestParam(defaultValue = "") String q, Model model) {
        String query = q.strip();
        if (query.length() > 160) query = query.substring(0, 160);
        String keyword = query.toLowerCase(Locale.ROOT);
        model.addAttribute("helpQuery", query);
        model.addAttribute("questions", faqService.published().stream()
                .filter(faq -> keyword.isEmpty()
                        || faq.getQuestion().toLowerCase(Locale.ROOT).contains(keyword)
                        || faq.getAnswer().toLowerCase(Locale.ROOT).contains(keyword))
                .toList());
        return "support/help-center";
    }
}
