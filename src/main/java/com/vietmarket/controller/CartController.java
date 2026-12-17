package com.vietmarket.controller;

import com.vietmarket.dto.CartItem;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.CartService;
import com.vietmarket.service.MessageService;
import com.vietmarket.service.NotificationService;
import com.vietmarket.service.OrderService;
import com.vietmarket.service.ProductCatalogService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Giỏ hàng: xem, thêm, sửa số lượng, xóa.
 * Giỏ lưu trong session nên không cần đăng nhập vẫn thêm được,
 * nhưng khi đặt hàng mới bắt buộc đăng nhập.
 */
@Controller
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final ProductCatalogService catalogService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    @GetMapping("/cart")
    public String view(HttpSession session, Model model) {
        List<CartItem> items = cartService.getItems(session);
        BigDecimal total = items.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        long sellers = items.stream().map(CartItem::getSellerId).distinct().count();
        BigDecimal shipping = OrderService.SHIPPING_FEE.multiply(BigDecimal.valueOf(sellers));
        model.addAttribute("items", items);
        model.addAttribute("total", total);
        model.addAttribute("shippingFee", shipping);
        model.addAttribute("grandTotal", total.add(shipping));
        addBadges(model);
        return "cart/index";
    }

    /** Thêm vào giỏ. Hỗ trợ cả form thường và AJAX. */
    @PostMapping("/cart/add")
    public String add(@RequestParam Long productId,
                      @RequestParam(required = false) Long variantId,
                      @RequestParam(defaultValue = "1") int quantity,
                      HttpSession session,
                      RedirectAttributes ra,
                      @RequestHeader(value = "X-Requested-With", required = false) String ajax) {
        try {
            cartService.add(session, catalogService.selectedItem(productId, variantId), quantity);
            if ("XMLHttpRequest".equals(ajax)) {
                return "redirect:/cart";
            }
            ra.addFlashAttribute("successMessage", "Đã thêm sản phẩm vào giỏ hàng!");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/product/" + productId;
    }

    @PostMapping("/product/{productId}/buy-now")
    public String buyNow(@PathVariable Long productId,
                         @RequestParam(required = false) Long variantId,
                         @RequestParam(defaultValue = "1") int quantity,
                         HttpSession session, RedirectAttributes ra) {
        try {
            Long itemId = catalogService.selectedItem(productId, variantId);
            var selection = cartService.prepareBuyNow(session, itemId, quantity);
            return "redirect:/checkout/buy-now/" + selection.token();
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/product/" + productId;
        }
    }

    /** Thêm nhanh từ danh sách sản phẩm (không chuyển trang). */
    @PostMapping("/cart/quick-add")
    @ResponseBody
    public java.util.Map<String, Object> quickAdd(@RequestParam Long productId,
                                                  @RequestParam(defaultValue = "1") int quantity,
                                                  HttpSession session) {
        try {
            cartService.add(session, catalogService.selectedItem(productId, null), quantity);
            return java.util.Map.of("ok", true, "count", cartService.getCount(session),
                    "message", "Đã thêm vào giỏ hàng");
        } catch (BusinessException ex) {
            return java.util.Map.of("ok", false, "message", ex.getMessage());
        }
    }

    @PostMapping("/cart/update")
    public String update(@RequestParam Long productId,
                         @RequestParam int quantity,
                         HttpSession session,
                         RedirectAttributes ra) {
        try {
            cartService.update(session, productId, quantity);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String remove(@RequestParam Long productId, HttpSession session, RedirectAttributes ra) {
        cartService.remove(session, productId);
        ra.addFlashAttribute("successMessage", "Đã xóa sản phẩm khỏi giỏ.");
        return "redirect:/cart";
    }

    @PostMapping("/cart/clear")
    public String clear(HttpSession session, RedirectAttributes ra) {
        cartService.clear(session);
        ra.addFlashAttribute("successMessage", "Đã xóa toàn bộ giỏ hàng.");
        return "redirect:/cart";
    }

    private void addBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
    }
}
