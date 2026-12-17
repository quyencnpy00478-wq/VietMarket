package com.vietmarket.controller;

import com.vietmarket.dto.ExchangeForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import com.vietmarket.util.Provinces;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * TRAO ĐỔI HÀNG HÓA - chức năng quan trọng nhất.
 * Gồm: danh sách tin trao đổi, gửi đề nghị, hộp thư đến, thương lượng,
 * chấp nhận/từ chối, giao hàng, hoàn tất, hủy.
 */
@Controller
@RequiredArgsConstructor
public class ExchangeController {

    private final ExchangeService exchangeService;
    private final ProductService productService;
    private final CategoryService categoryService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    /** Danh sách sản phẩm đang được trao đổi (công khai). */
    @GetMapping("/exchange")
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long category,
                       @RequestParam(required = false) String province,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        var result = productService.searchExchange(q, category, province, "newest", page, 12);
        model.addAttribute("page", result);
        model.addAttribute("products", result.getContent());
        model.addAttribute("categories", categoryService.findAllActive());
        model.addAttribute("provinces", Provinces.ALL);
        model.addAttribute("q", q);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedProvince", province);
        addBadges(model);
        return "exchange/list";
    }

    /** Form gửi đề nghị trao đổi cho một sản phẩm. */
    @GetMapping("/exchange/new/{productId}")
    public String newRequest(@PathVariable Long productId, Model model, RedirectAttributes ra) {
        User me = currentUser.require();
        Product target = productService.findById(productId);

        if (target.getSeller().getId().equals(me.getId())) {
            ra.addFlashAttribute("errorMessage", "Đây là sản phẩm của bạn, không thể tự trao đổi.");
            return "redirect:/product/" + productId;
        }
        if (target.getTradeType() == TradeType.SALE) {
            ra.addFlashAttribute("errorMessage", "Sản phẩm này chỉ bán, không nhận trao đổi.");
            return "redirect:/product/" + productId;
        }

        if (!model.containsAttribute("exchangeForm")) {
            ExchangeForm form = new ExchangeForm();
            form.setTargetProductId(productId);
            model.addAttribute("exchangeForm", form);
        }
        model.addAttribute("target", target);
        // Chỉ hiện sản phẩm của mình đang còn hàng để đem đổi
        model.addAttribute("myProducts", productService.findBySeller(me.getId()).stream()
                .filter(Product::isAvailable)
                .toList());
        addBadges(model);
        return "exchange/new";
    }

    /** Gửi đề nghị trao đổi. */
    @PostMapping("/exchange/new")
    public String create(@Valid @ModelAttribute("exchangeForm") ExchangeForm form,
                         BindingResult binding,
                         Model model,
                         RedirectAttributes ra) {
        User me = currentUser.require();

        // QUAN TRỌNG: phải kiểm tra lỗi nhập liệu TRƯỚC khi dùng dữ liệu form.
        // Nếu gọi findById(form.getTargetProductId()) khi id còn null sẽ ném
        // IllegalArgumentException và trả về lỗi 500 thay vì báo lỗi cho người dùng.
        if (binding.hasErrors()) {
            model.addAttribute("target", form.getTargetProductId() == null ? null
                    : productService.findById(form.getTargetProductId()));
            model.addAttribute("myProducts", productService.findBySeller(me.getId()).stream()
                    .filter(Product::isAvailable).toList());
            addBadges(model);
            return "exchange/new";
        }

        Product target = productService.findById(form.getTargetProductId());
        try {
            ExchangeRequest req = exchangeService.create(form, me);
            ra.addFlashAttribute("successMessage",
                    "Đã gửi đề nghị trao đổi. Mã giao dịch: " + req.getCode());
            return "redirect:/exchange/" + req.getId();
        } catch (BusinessException | ForbiddenException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("target", target);
            model.addAttribute("myProducts", productService.findBySeller(me.getId()).stream()
                    .filter(Product::isAvailable).toList());
            addBadges(model);
            return "exchange/new";
        }
    }

    /** Hộp thư trao đổi: yêu cầu nhận được + đã gửi. */
    @GetMapping("/exchange/inbox")
    public String inbox(@RequestParam(required = false) String tab, Model model) {
        User me = currentUser.require();
        List<ExchangeRequest> received = exchangeService.inboxOf(me.getId());
        List<ExchangeRequest> sent = exchangeService.sentBy(me.getId());
        model.addAttribute("received", received);
        model.addAttribute("sent", sent);
        model.addAttribute("receivedCount", received.size());
        model.addAttribute("sentCount", sent.size());
        // Tab đang xem: "received" (mặc định) hoặc "sent"
        model.addAttribute("tab", tab == null ? "received" : tab);
        model.addAttribute("requests", "sent".equals(tab) ? sent : received);
        addBadges(model);
        return "exchange/inbox";
    }

    /** Chi tiết một giao dịch trao đổi. */
    @GetMapping("/exchange/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User me = currentUser.require();
        ExchangeRequest req = exchangeService.findForUser(id, me);

        model.addAttribute("req", req);
        model.addAttribute("isOwner", req.getOwner().getId().equals(me.getId()));
        model.addAttribute("isRequester", req.getRequester().getId().equals(me.getId()));
        model.addAttribute("statuses", ExchangeStatus.values());
        addBadges(model);
        return "exchange/detail";
    }

    /** Chấp nhận / từ chối đề nghị. */
    @PostMapping("/exchange/{id}/respond")
    public String respond(@PathVariable Long id,
                          @RequestParam boolean accept,
                          RedirectAttributes ra) {
        try {
            exchangeService.respond(id, accept, currentUser.require());
            ra.addFlashAttribute("successMessage",
                    accept ? "Đã chấp nhận đề nghị trao đổi." : "Đã từ chối đề nghị trao đổi.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    /** Chấp nhận đề nghị trao đổi (nút riêng trong hộp thư). */
    @PostMapping("/exchange/{id}/accept")
    public String accept(@PathVariable Long id, RedirectAttributes ra) {
        try {
            exchangeService.respond(id, true, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã chấp nhận đề nghị trao đổi.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    /** Từ chối đề nghị trao đổi (nút riêng trong hộp thư). */
    @PostMapping("/exchange/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes ra) {
        try {
            exchangeService.respond(id, false, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã từ chối đề nghị trao đổi.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    /** Bắt đầu giao hàng (alias của /ship để khớp nút trong hộp thư). */
    @PostMapping("/exchange/{id}/shipping")
    public String shipping(@PathVariable Long id, RedirectAttributes ra) {
        try {
            exchangeService.ship(id, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã chuyển sang trạng thái đang giao hàng.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    /** Thương lượng: cập nhật ghi chú và số tiền bù. */
    @PostMapping("/exchange/{id}/negotiate")
    public String negotiate(@PathVariable Long id,
                            @RequestParam String note,
                            @RequestParam(required = false) BigDecimal cashDifference,
                            RedirectAttributes ra) {
        try {
            exchangeService.negotiate(id, note, cashDifference, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã gửi nội dung thương lượng.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    @PostMapping("/exchange/{id}/ship")
    public String ship(@PathVariable Long id, RedirectAttributes ra) {
        try {
            exchangeService.ship(id, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã chuyển sang trạng thái đang giao hàng.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    @PostMapping("/exchange/{id}/complete")
    public String complete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            exchangeService.complete(id, currentUser.require());
            ra.addFlashAttribute("successMessage", "Giao dịch trao đổi đã hoàn tất!");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    @PostMapping("/exchange/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        try {
            exchangeService.cancel(id, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã hủy giao dịch trao đổi.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/exchange/" + id;
    }

    private void addBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
    }
}
