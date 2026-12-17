package com.vietmarket.service;

import com.vietmarket.entity.Order;
import com.vietmarket.entity.OrderDetail;
import com.vietmarket.entity.OrderStatus;
import com.vietmarket.entity.Product;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.util.MoneyUtil;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gửi email thông báo qua Gmail SMTP.
 *
 * - Nội dung email được soạn NGAY trong luồng hiện tại (tránh lỗi lazy-loading),
 *   việc gửi thật chạy ở luồng riêng nên không làm chậm trang web.
 * - Nếu đang trong giao dịch DB thì chỉ gửi SAU KHI lưu DB thành công (afterCommit).
 * - Gửi lỗi (sai mật khẩu, mất mạng...) chỉ ghi log, KHÔNG làm hỏng đăng ký/đặt hàng.
 */
@Service
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String fromAddress;
    private final String fromName;
    private final String baseUrl;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "mail-sender");
        t.setDaemon(true);
        return t;
    });

    public EmailService(JavaMailSender mailSender,
                        @Value("${vietmarket.mail.enabled:true}") boolean enabled,
                        @Value("${spring.mail.username:}") String fromAddress,
                        @Value("${vietmarket.mail.from-name:VIETMARKET}") String fromName,
                        @Value("${vietmarket.base-url:http://localhost:8081}") String baseUrl) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
        this.baseUrl = baseUrl;
    }

    // ============================================================
    // 1. ĐĂNG KÝ TÀI KHOẢN
    // ============================================================
    public void sendWelcome(User user) {
        String body = layout("Chào mừng bạn đến với VIETMARKET!",
                "<p>Xin chào <b>" + esc(user.getFullName()) + "</b>,</p>"
                        + "<p>Tài khoản của bạn đã được tạo thành công.</p>"
                        + table(row("Email đăng nhập", esc(user.getEmail()))
                        + row("Số điện thoại", esc(user.getPhone()))
                        + row("Tỉnh/Thành", esc(user.getProvince())))
                        + "<p>Bạn có thể bắt đầu mua bán và trao đổi hàng hóa ngay bây giờ.</p>"
                        + button("Đăng nhập VIETMARKET", baseUrl + "/login")
                        + "<p style='color:#888;font-size:13px'>Vì lý do bảo mật, chúng tôi không bao giờ gửi mật khẩu qua email.</p>");
        queue(user.getEmail(), "Chào mừng bạn đến với VIETMARKET", body);
    }

    // ============================================================
    // 2. ĐĂNG SẢN PHẨM
    // ============================================================
    public void sendProductPosted(Product p) {
        User seller = p.getSeller();
        String body = layout("Đăng sản phẩm thành công",
                "<p>Xin chào <b>" + esc(seller.getFullName()) + "</b>,</p>"
                        + "<p>Sản phẩm của bạn đã được đăng lên VIETMARKET:</p>"
                        + table(row("Tên sản phẩm", esc(p.getName()))
                        + row("Giá bán", MoneyUtil.format(p.getPrice()))
                        + row("Số lượng", String.valueOf(p.getQuantity()))
                        + row("Danh mục", p.getCategory() == null ? "" : esc(p.getCategory().getName()))
                        + row("Thời gian đăng", now()))
                        + button("Xem sản phẩm", baseUrl + "/product/" + p.getId()));
        queue(seller.getEmail(), "Đăng sản phẩm thành công: " + p.getName(), body);
    }

    // ============================================================
    // 3. ĐẶT HÀNG / THANH TOÁN
    // ============================================================
    /** Gửi cho NGƯỜI MUA: xác nhận đặt hàng và thanh toán. */
    public void sendOrderToBuyer(Order o) {
        String body = layout("Đặt hàng thành công",
                "<p>Xin chào <b>" + esc(o.getBuyer().getFullName()) + "</b>,</p>"
                        + "<p>Cảm ơn bạn đã đặt hàng tại VIETMARKET. Thông tin đơn hàng:</p>"
                        + orderTable(o)
                        + button("Xem đơn hàng", baseUrl + "/orders/" + o.getId()));
        queue(o.getBuyer().getEmail(), "Xác nhận đơn hàng " + o.getCode(), body);
    }

    /** Gửi cho NGƯỜI BÁN: có đơn hàng mới. */
    public void sendOrderToSeller(Order o) {
        String body = layout("Bạn có đơn hàng mới",
                "<p>Xin chào <b>" + esc(o.getSeller().getFullName()) + "</b>,</p>"
                        + "<p><b>" + esc(o.getBuyer().getFullName()) + "</b> vừa đặt hàng của bạn. Vui lòng xác nhận đơn sớm.</p>"
                        + orderTable(o)
                        + button("Xử lý đơn hàng", baseUrl + "/orders/" + o.getId()));
        queue(o.getSeller().getEmail(), "Đơn hàng mới " + o.getCode(), body);
    }

    /** Gửi cho bên còn lại khi trạng thái đơn thay đổi. */
    public void sendOrderStatus(Order o, User notifyTo, OrderStatus newStatus) {
        String body = layout("Đơn hàng " + esc(o.getCode()) + " đã cập nhật",
                "<p>Xin chào <b>" + esc(notifyTo.getFullName()) + "</b>,</p>"
                        + "<p>Trạng thái mới của đơn hàng: <b>" + esc(newStatus.getLabel()) + "</b></p>"
                        + orderTable(o)
                        + button("Xem đơn hàng", baseUrl + "/orders/" + o.getId()));
        queue(notifyTo.getEmail(), "Đơn " + o.getCode() + ": " + newStatus.getLabel(), body);
    }

    // ============================================================
    // Phần dùng chung
    // ============================================================
    private String orderTable(Order o) {
        StringBuilder items = new StringBuilder();
        for (OrderDetail d : o.getDetails()) {
            items.append("<tr>")
                    .append("<td style='padding:6px 8px;border-bottom:1px solid #eee'>").append(esc(d.getProductName())).append("</td>")
                    .append("<td style='padding:6px 8px;border-bottom:1px solid #eee;text-align:center'>").append(d.getQuantity()).append("</td>")
                    .append("<td style='padding:6px 8px;border-bottom:1px solid #eee;text-align:right'>").append(MoneyUtil.format(d.getSubtotal())).append("</td>")
                    .append("</tr>");
        }
        return table(row("Mã đơn", "<b>" + esc(o.getCode()) + "</b>")
                + row("Người nhận", esc(o.getReceiverName()) + " - " + esc(o.getReceiverPhone()))
                + row("Địa chỉ giao", esc(o.getShippingAddress()))
                + row("Thanh toán", paymentLabel(o.getPaymentMethod()))
                + row("Trạng thái", esc(o.getStatus().getLabel())))
                + "<table style='width:100%;border-collapse:collapse;margin:12px 0;font-size:14px'>"
                + "<tr style='background:#f5f5f5'><th style='padding:6px 8px;text-align:left'>Sản phẩm</th>"
                + "<th style='padding:6px 8px'>SL</th><th style='padding:6px 8px;text-align:right'>Thành tiền</th></tr>"
                + items + "</table>"
                + table(row("Tiền hàng", MoneyUtil.format(o.getTotalAmount()))
                + row("Phí vận chuyển", MoneyUtil.format(o.getShippingFee()))
                + row("<b>Tổng thanh toán</b>", "<b style='color:#d0021b'>" + MoneyUtil.format(o.getGrandTotal()) + "</b>"));
    }

    private String paymentLabel(String m) {
        if (m == null) return "Thanh toán khi nhận hàng (COD)";
        return switch (m) {
            case "BANK" -> "Chuyển khoản ngân hàng";
            case "MOMO" -> "Ví MoMo";
            default -> "Thanh toán khi nhận hàng (COD)";
        };
    }

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));
    }

    private static String esc(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }

    private static String row(String label, String value) {
        return "<tr><td style='padding:4px 8px;color:#666;width:140px;vertical-align:top'>" + label
                + "</td><td style='padding:4px 8px'>" + value + "</td></tr>";
    }

    private static String table(String rows) {
        return "<table style='border-collapse:collapse;font-size:14px;margin:8px 0'>" + rows + "</table>";
    }

    private static String button(String text, String url) {
        return "<p style='margin:20px 0'><a href='" + url + "' style='background:#16a34a;color:#fff;padding:10px 20px;"
                + "border-radius:6px;text-decoration:none;font-weight:bold'>" + text + "</a></p>";
    }

    private String layout(String title, String content) {
        return "<div style='font-family:Arial,Helvetica,sans-serif;max-width:600px;margin:auto;border:1px solid #e5e5e5;border-radius:8px;overflow:hidden'>"
                + "<div style='background:#16a34a;color:#fff;padding:16px 20px;font-size:20px;font-weight:bold'>VIETMARKET</div>"
                + "<div style='padding:20px;color:#222;line-height:1.5'>"
                + "<h2 style='margin-top:0'>" + title + "</h2>" + content + "</div>"
                + "<div style='background:#fafafa;color:#999;padding:12px 20px;font-size:12px'>"
                + "Đây là email tự động từ VIETMARKET, vui lòng không trả lời.</div></div>";
    }

    public void requirePasswordResetDelivery() {
        if (!canSend(fromAddress)) {
            throw new BusinessException("Dịch vụ gửi mã xác nhận chưa được cấu hình.");
        }
    }

    public void sendPasswordResetCode(User user, String code) {
        try {
            sendMessage(user.getEmail(), "[VIETMARKET] Mã đặt lại mật khẩu",
                    layout("Đặt lại mật khẩu", "<p>Mã xác nhận có hiệu lực trong 15 phút.</p><p><strong>"
                            + esc(code) + "</strong></p>"));
        } catch (Exception ex) {
            log.warn("Gửi mã đặt lại mật khẩu thất bại: {}", ex.getClass().getSimpleName());
            throw new BusinessException("Chưa gửi được mã xác nhận. Vui lòng thử lại sau.");
        }
    }

    public void sendSellerApplicationDecision(User applicant, String storeName, boolean approved, String reason) {
        if (applicant == null || applicant.getEmail() == null) {
            return;
        }
        String subject = approved
                ? "[VIETMARKET] Hồ sơ gian hàng \"" + storeName + "\" đã được phê duyệt"
                : "[VIETMARKET] Kết quả xét duyệt hồ sơ người bán \"" + storeName + "\"";
        String body = approved
                ? "<p>Xin chào <strong>" + esc(applicant.getFullName()) + "</strong>,</p>"
                  + "<p>Hồ sơ đăng ký người bán cho gian hàng <strong>" + esc(storeName) + "</strong> đã được phê duyệt.</p>"
                  + "<p>Tài khoản của bạn đã được mở quyền Người bán và Kênh quản lý gian hàng.</p>"
                  + button("Mở Kênh người bán", baseUrl + "/seller")
                : "<p>Xin chào <strong>" + esc(applicant.getFullName()) + "</strong>,</p>"
                  + "<p>Hồ sơ gian hàng <strong>" + esc(storeName) + "</strong> hiện chưa đạt yêu cầu xét duyệt.</p>"
                  + "<p><strong>Lý do từ chối:</strong> " + esc(reason) + "</p>"
                  + "<p>Bạn có thể chỉnh sửa lại hồ sơ và gửi xét duyệt lại bất cứ lúc nào.</p>"
                  + button("Chỉnh sửa hồ sơ", baseUrl + "/seller/register");
        queue(applicant.getEmail(), subject, layout(approved ? "Chúc mừng trở thành Người bán" : "Cập nhật hồ sơ người bán", body));
    }

    /** Đưa vào hàng đợi: gửi sau khi giao dịch DB commit (nếu có). */
    private void queue(String to, String subject, String html) {
        if (!canSend(to)) {
            return;
        }
        Runnable job = () -> executor.execute(() -> doSend(to, subject, html));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    job.run();
                }
            });
        } else {
            job.run();
        }
    }

    private boolean canSend(String to) {
        if (!enabled) {
            log.info("Email đang tắt (vietmarket.mail.enabled=false), bỏ qua thư gửi tới {}", to);
            return false;
        }
        if (to == null || to.isBlank()) {
            return false;
        }
        if (fromAddress == null || !fromAddress.contains("@") || fromAddress.startsWith("DIEN_")) {
            log.warn("Chưa cấu hình Gmail trong application.properties (spring.mail.username/password) nên không gửi được email tới {}", to);
            return false;
        }
        return true;
    }

    private void doSend(String to, String subject, String html) {
        try {
            sendMessage(to, subject, html);
            log.info("Đã gửi email '{}' tới {}", subject, to);
        } catch (Exception ex) {
            log.error("Gửi email tới {} thất bại: {}", to, ex.getMessage());
        }
    }

    private void sendMessage(String to, String subject, String html) throws Exception {
        MimeMessage msg = mailSender.createMimeMessage();
        MimeMessageHelper h = new MimeMessageHelper(msg, false, "UTF-8");
        h.setFrom(fromAddress, fromName);
        h.setTo(to);
        h.setSubject(subject);
        h.setText(html, true);
        mailSender.send(msg);
    }
}
