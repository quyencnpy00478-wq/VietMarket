package com.vietmarket.controller;

import com.vietmarket.entity.PickupWindow;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.ReturnPickupService;
import com.vietmarket.service.ReturnRefundService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class ReturnPickupController {
    private final CurrentUser currentUser;
    private final ReturnPickupService pickup;
    private final ReturnRefundService refunds;

    @PostMapping("/orders/{orderId}/returns")
    public String requestRefund(@PathVariable Long orderId, @RequestParam String reason,
                                @RequestParam(defaultValue = "") String description, RedirectAttributes flash) {
        try {
            refunds.requestRefund(orderId, reason, description, currentUser.require());
            flash.addFlashAttribute("successMessage", "Đã gửi yêu cầu hoàn tiền cho người bán.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + orderId + "#doi-tra";
    }

    @PostMapping("/orders/{orderId}/returns/{returnId}/review")
    public String sellerReview(@PathVariable Long orderId, @PathVariable Long returnId,
                               @RequestParam String decision, @RequestParam(defaultValue = "") String note,
                               RedirectAttributes flash) {
        try {
            if (!decision.equals("approve") && !decision.equals("reject")) {
                throw new BusinessException("Quyết định không hợp lệ.");
            }
            refunds.reviewBySeller(orderId, returnId, decision.equals("approve"), note, currentUser.require());
            flash.addFlashAttribute("successMessage", "Đã gửi quyết định cho người mua.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + orderId + "#doi-tra";
    }

    @PostMapping("/orders/{orderId}/returns/{returnId}/refund/paid")
    public String confirmRefundPaid(@PathVariable Long orderId, @PathVariable Long returnId, RedirectAttributes flash) {
        try {
            refunds.confirmPaidBySeller(orderId, returnId, currentUser.require());
            flash.addFlashAttribute("successMessage", "Đã ghi nhận bạn hoàn tiền cho người mua.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + orderId + "#doi-tra";
    }

    @PostMapping("/orders/{orderId}/returns/{returnId}/pickup/handover")
    public String confirmHandover(@PathVariable Long orderId, @PathVariable Long returnId, RedirectAttributes flash) {
        try {
            pickup.confirmHandover(orderId, returnId, currentUser.require());
            flash.addFlashAttribute("successMessage", "Đã ghi nhận bạn bàn giao kiện hàng cho shipper.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + orderId + "#doi-tra";
    }

    @PostMapping("/orders/{orderId}/returns/{returnId}/pickup/book")
    public String book(@PathVariable Long orderId, @PathVariable Long returnId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam PickupWindow window, @RequestParam String name,
                       @RequestParam String phone, RedirectAttributes flash) {
        try {
            pickup.book(orderId, returnId, currentUser.require(), date, window, name, phone);
            flash.addFlashAttribute("successMessage", "Đã gửi lịch lấy hàng. Vui lòng chờ CSKH xác nhận.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + orderId + "#doi-tra";
    }

    @PostMapping("/orders/{orderId}/returns/{returnId}/pickup/receive")
    public String receive(@PathVariable Long orderId, @PathVariable Long returnId, RedirectAttributes flash) {
        try {
            pickup.receive(orderId, returnId, currentUser.require());
            flash.addFlashAttribute("successMessage", "Đã xác nhận nhận lại hàng.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + orderId + "#doi-tra";
    }

    @PostMapping("/cs/returns/{returnId}/pickup/{action}")
    public String staffAction(@PathVariable Long returnId, @PathVariable String action,
                              @RequestParam(required = false) String pin, @RequestParam(required = false) String reason,
                              RedirectAttributes flash) {
        var staff = currentUser.require();
        try {
            String message = switch (action) {
                case "schedule" -> {
                    pickup.schedule(returnId, staff);
                    yield "Đã xác nhận lịch lấy hàng mô phỏng.";
                }
                case "collect" -> {
                    pickup.collect(returnId, staff, pin);
                    yield "Đã xác nhận lấy hàng. Chờ người bán nhận lại hàng.";
                }
                case "fail" -> {
                    pickup.fail(returnId, staff, reason);
                    yield "Đã báo khách đặt lại lịch lấy hàng.";
                }
                default -> throw new BusinessException("Thao tác lấy hàng không hợp lệ.");
            };
            flash.addFlashAttribute("successMessage", message);
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cs/returns/" + returnId + "#doi-tra";
    }
}
