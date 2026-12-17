package com.vietmarket.controller;

import com.vietmarket.dto.CheckoutForm;
import com.vietmarket.dto.CartItem;
import com.vietmarket.entity.Order;
import com.vietmarket.entity.OrderStatus;
import com.vietmarket.entity.PickupWindow;
import com.vietmarket.entity.RefundStatus;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import com.vietmarket.util.Provinces;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Đặt hàng và quản lý đơn hàng.
 */
@Controller
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;
    private final AddressService addressService;
    private final ReviewService reviewService;
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CurrentUser currentUser;
    private final ReturnPickupService pickup;
    private final OrderEvidenceStorage evidenceStorage;
    private final ReturnRefundService refunds;

    /** Trang thanh toán cho giỏ hàng hoặc một lựa chọn mua ngay. */
    @GetMapping({"/checkout", "/checkout/buy-now/{token}"})
    public String checkoutPage(@PathVariable(required = false) UUID token, HttpSession session,
                               Model model, RedirectAttributes ra) {
        User user = currentUser.require();
        try {
            List<CartItem> items = checkoutItems(session, token);
            if (items.isEmpty()) {
                throw new BusinessException("Giỏ hàng đang trống, hãy chọn sản phẩm trước.");
            }
            if (!model.containsAttribute("checkoutForm")) {
                CheckoutForm form = new CheckoutForm();
                form.setReceiverName(user.getFullName());
                form.setReceiverPhone(user.getPhone());
                form.setProvince(user.getProvince());
                model.addAttribute("checkoutForm", form);
            }
            return renderCheckout(token, model, user, items);
        } catch (BusinessException ex) {
            return checkoutUnavailable(token, ra, ex);
        }
    }

    /** Xác nhận đặt hàng. */
    @PostMapping({"/checkout", "/checkout/buy-now/{token}"})
    public String placeOrder(@PathVariable(required = false) UUID token,
                             @Valid @ModelAttribute("checkoutForm") CheckoutForm form,
                             BindingResult binding,
                             HttpSession session,
                             Model model,
                             RedirectAttributes ra) {
        User user = currentUser.require();
        List<CartItem> items;
        try {
            items = checkoutItems(session, token);
            if (items.isEmpty()) {
                throw new BusinessException("Giỏ hàng đang trống, hãy chọn sản phẩm trước.");
            }
        } catch (BusinessException ex) {
            return checkoutUnavailable(token, ra, ex);
        }

        if (binding.hasErrors()) {
            return renderCheckout(token, model, user, items);
        }

        try {
            List<Order> orders;
            if (token == null) {
                orders = orderService.placeOrder(user, form, session);
            } else {
                var selection = cartService.requireBuyNow(session, token);
                synchronized (selection) {
                    cartService.requireBuyNow(session, token);
                    orders = orderService.placeBuyNowOrder(user, form, selection);
                    cartService.finishBuyNow(session, selection);
                }
            }
            ra.addFlashAttribute("successMessage",
                    "Đặt hàng thành công! Bạn có " + orders.size() + " đơn hàng mới.");
            return orders.size() == 1 ? "redirect:/orders/" + orders.getFirst().getId() : "redirect:/orders";
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return renderCheckout(token, model, user, items);
        }
    }

    private List<CartItem> checkoutItems(HttpSession session, UUID token) {
        if (token == null) {
            return cartService.getItems(session);
        }
        var selection = cartService.requireBuyNow(session, token);
        return List.of(cartService.singlePurchase(selection.productId(), selection.quantity()));
    }

    private String checkoutUnavailable(UUID token, RedirectAttributes ra, BusinessException ex) {
        ra.addFlashAttribute("errorMessage", ex.getMessage());
        return token == null ? "redirect:/cart" : "redirect:/products";
    }

    private String renderCheckout(UUID token, Model model, User user, List<CartItem> items) {
        BigDecimal total = items.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        long sellers = items.stream().map(CartItem::getSellerId).distinct().count();
        BigDecimal shipping = OrderService.SHIPPING_FEE.multiply(BigDecimal.valueOf(sellers));
        model.addAttribute("buyNowToken", token);
        model.addAttribute("items", items);
        model.addAttribute("total", total);
        model.addAttribute("shippingFee", shipping);
        model.addAttribute("grandTotal", total.add(shipping));
        model.addAttribute("provinces", Provinces.ALL);
        model.addAttribute("addresses", addressService.ofUser(user.getId()));
        addBadges(model);
        return "order/checkout";
    }

    /** Lịch sử mua hàng. */
    @GetMapping("/orders")
    public String myOrders(Model model) {
        User user = currentUser.require();
        model.addAttribute("orders", orderService.ofBuyer(user.getId()));
        addBadges(model);
        return "order/list";
    }

    /** Chi tiết đơn hàng + timeline trạng thái. */
    @GetMapping("/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model) {
        User user = currentUser.require();
        Order order = orderService.findForUser(id, user);

        model.addAttribute("order", order);
        model.addAttribute("isBuyer", order.getBuyer().getId().equals(user.getId()));
        model.addAttribute("isSeller", order.getSeller().getId().equals(user.getId()));
        model.addAttribute("canReview", reviewService.canReview(id, user.getId()));
        var requests = pickup.forOrder(id);
        model.addAttribute("returnRequests", requests);
        model.addAttribute("canRequestRefund", refunds.isWithinReturnWindow(order)
                && requests.stream().noneMatch(r -> r.getStatus().isOpen()
                    || r.getRefundStatus() == RefundStatus.PAID));
        model.addAttribute("canUploadPacking", orderService.canUploadPacking(order));
        model.addAttribute("canUploadUnboxing", orderService.canUploadUnboxing(order));
        var pickupStart = pickup.today();
        model.addAttribute("pickupStart", pickupStart);
        model.addAttribute("pickupEnd", pickupStart.plusDays(14));
        model.addAttribute("pickupWindows", PickupWindow.values());
        model.addAttribute("statuses", OrderStatus.values());
        addBadges(model);
        return "order/detail";
    }

    @PostMapping("/orders/{id}/evidence")
    public String uploadEvidence(@PathVariable Long id, @RequestParam("video") MultipartFile video,
                                 RedirectAttributes flash) {
        try {
            orderService.uploadEvidence(id, currentUser.require(), video);
            flash.addFlashAttribute("successMessage", "Đã lưu video minh chứng.");
        } catch (BusinessException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + id + "#video-minh-chung";
    }

    @GetMapping("/orders/{id}/evidence/{kind}")
    public ResponseEntity<Resource> evidence(@PathVariable Long id, @PathVariable String kind) {
        User actor = currentUser.require();
        Order order = orderService.findById(id);
        if (!actor.isCustomerService() && !order.getBuyer().getId().equals(actor.getId())
                && !order.getSeller().getId().equals(actor.getId())) {
            throw new ForbiddenException("Bạn không có quyền xem video minh chứng của đơn này.");
        }
        String key = switch (kind) {
            case "packing" -> order.getPackingVideo();
            case "unboxing" -> order.getUnboxingVideo();
            default -> throw new NotFoundException("Không tìm thấy video minh chứng.");
        };
        Resource video = evidenceStorage.open(key);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(evidenceStorage.contentType(key)).body(video);
    }

    /** Đổi trạng thái đơn (người bán xác nhận/giao, người mua xác nhận đã nhận). */
    @PostMapping("/orders/{id}/status")
    public String changeStatus(@PathVariable Long id,
                               @RequestParam String status,
                               RedirectAttributes ra) {
        try {
            orderService.changeStatus(id, OrderStatus.valueOf(status), currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã cập nhật trạng thái đơn hàng.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    /** Hủy đơn hàng. */
    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        try {
            orderService.changeStatus(id, OrderStatus.CANCELLED, currentUser.require());
            ra.addFlashAttribute("successMessage", "Đã hủy đơn hàng và hoàn lại tồn kho.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    private void addBadges(Model model) {
        var user = currentUser.get();
        if (user != null) {
            model.addAttribute("unreadMessages", messageService.unreadCount(user.getId()));
            model.addAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
        }
    }
}
