package com.vietmarket.config;

import com.vietmarket.entity.Category;
import com.vietmarket.entity.Faq;
import com.vietmarket.entity.TicketCategory;
import com.vietmarket.repository.CategoryRepository;
import com.vietmarket.repository.FaqRepository;
import com.vietmarket.repository.TicketCategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Nạp dữ liệu nền cho module CSKH: 10 loại yêu cầu hỗ trợ và một số FAQ mẫu.
 *
 * Chạy SAU LocalDatabaseResetter (Order 2) và chỉ thêm dữ liệu khi bảng còn trống,
 * nên không bao giờ ghi đè hay xoá dữ liệu người dùng đã tạo.
 */
@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class CsDataInitializer implements CommandLineRunner {

    private final TicketCategoryRepository categoryRepository;
    private final FaqRepository faqRepository;
    private final CategoryRepository productCategoryRepository;

    @Override
    @Transactional
    public void run(String... args) {
        seedProductCategories();
        seedCategories();
        seedFaqs();
    }

    /**
     * Nạp danh mục sản phẩm cơ bản nếu bảng còn trống.
     * Không có danh mục thì không thể đăng bán sản phẩm (form bắt buộc chọn danh mục).
     */
    private void seedProductCategories() {
        if (productCategoryRepository.count() > 0) {
            return;
        }
        List<String[]> defs = List.of(
                new String[]{"Điện thoại", "dien-thoai", "bi-phone"},
                new String[]{"Laptop", "laptop", "bi-laptop"},
                new String[]{"Máy tính bảng", "may-tinh-bang", "bi-tablet"},
                new String[]{"Phụ kiện", "phu-kien", "bi-headphones"},
                new String[]{"Đồng hồ", "dong-ho", "bi-smartwatch"},
                new String[]{"Máy ảnh", "may-anh", "bi-camera"},
                new String[]{"Gia dụng", "gia-dung", "bi-house"},
                new String[]{"Thời trang", "thoi-trang", "bi-bag"},
                new String[]{"Sách", "sach", "bi-book"},
                new String[]{"Thể thao", "the-thao", "bi-bicycle"}
        );
        int order = 1;
        for (String[] d : defs) {
            Category c = new Category(d[0], d[1], d[2], order++);
            c.setActive(true);
            productCategoryRepository.save(c);
        }
        log.info("CSKH: đã nạp {} danh mục sản phẩm.", defs.size());
    }

    private void seedCategories() {
        if (categoryRepository.count() > 0) {
            return;
        }
        List<String[]> defs = List.of(
                new String[]{"PRODUCT_ADVICE", "Tư vấn sản phẩm", "Hỏi thông tin, so sánh, chọn sản phẩm phù hợp"},
                new String[]{"ORDER_ISSUE", "Hỏi về đơn hàng", "Kiểm tra tình trạng, thay đổi thông tin đơn"},
                new String[]{"NOT_DELIVERED", "Không nhận được hàng", "Đơn báo đã giao nhưng khách chưa nhận"},
                new String[]{"DEFECTIVE_PRODUCT", "Sản phẩm bị lỗi", "Hàng hỏng, sai mẫu, thiếu phụ kiện"},
                new String[]{"PAYMENT_FAILED", "Thanh toán thất bại", "Giao dịch lỗi, trừ tiền nhưng chưa ghi nhận"},
                new String[]{"RETURN_REQUEST", "Đổi trả sản phẩm", "Yêu cầu đổi hoặc trả lại hàng"},
                new String[]{"REFUND_REQUEST", "Hoàn tiền", "Đề nghị hoàn lại tiền đã thanh toán"},
                new String[]{"SELLER_COMPLAINT", "Khiếu nại người bán", "Thái độ, hàng giả, không giao hàng"},
                new String[]{"ACCOUNT_ISSUE", "Vấn đề tài khoản", "Đăng nhập, đổi mật khẩu, khoá tài khoản"},
                new String[]{"SERVICE_FEEDBACK", "Góp ý dịch vụ", "Góp ý chất lượng website và dịch vụ"}
        );
        int order = 1;
        for (String[] d : defs) {
            TicketCategory c = new TicketCategory();
            c.setCode(d[0]);
            c.setName(d[1]);
            c.setDescription(d[2]);
            c.setSortOrder(order++);
            c.setActive(true);
            categoryRepository.save(c);
        }
        log.info("CSKH: đã nạp {} loại yêu cầu hỗ trợ.", defs.size());
    }

    private void seedFaqs() {
        if (faqRepository.count() > 0) {
            return;
        }
        List<String[]> defs = List.of(
                new String[]{"Làm sao để đổi trả hàng?",
                        "Bạn vào Đơn hàng của tôi, chọn đơn đã giao, bấm \"Yêu cầu đổi trả\" trong vòng 7 ngày kể từ khi nhận hàng. Nhân viên CSKH sẽ liên hệ trong 24 giờ.",
                        "Đổi trả"},
                new String[]{"Bao lâu thì tôi nhận được hàng?",
                        "Thời gian giao hàng từ 2-5 ngày làm việc tuỳ khu vực. Bạn có thể theo dõi trạng thái trong mục Đơn hàng của tôi.",
                        "Đơn hàng"},
                new String[]{"Tôi có thể thanh toán khi nhận hàng không?",
                        "Có. VietMarket hỗ trợ thanh toán khi nhận hàng (COD), chuyển khoản ngân hàng và ví điện tử MoMo.",
                        "Thanh toán"},
                new String[]{"Làm sao để trở thành người bán?",
                        "Bạn bấm \"Đăng ký bán\" trên thanh menu, điền thông tin gian hàng và chờ quản trị viên duyệt.",
                        "Người bán"},
                new String[]{"Tôi quên mật khẩu thì phải làm sao?",
                        "Vào trang Đăng nhập, bấm \"Quên mật khẩu\", nhập email đã đăng ký để đặt lại mật khẩu mới.",
                        "Tài khoản"}
        );
        int order = 1;
        for (String[] d : defs) {
            Faq f = new Faq();
            f.setQuestion(d[0]);
            f.setAnswer(d[1]);
            f.setCategory(d[2]);
            f.setSortOrder(order++);
            f.setActive(true);
            f.setStatus(Faq.STATUS_PUBLISHED);
            faqRepository.save(f);
        }
        log.info("CSKH: đã nạp {} câu hỏi thường gặp mẫu.", defs.size());
    }
}
