# Báo cáo sử dụng AI — VietMarket
Môn: Phát triển web nâng cao cùng AI (Java)

## 1. Công cụ đã sử dụng
ChatGPT: đọc mã nguồn, đối chiếu yêu cầu, hỗ trợ sửa Java/Spring MVC, Thymeleaf, SQL và hướng dẫn chạy. Không xác nhận các công cụ khác nếu chưa thực sự sử dụng.

## 2. Prompt quan trọng
- “kiểm tra lỗi giúp tôi” (đính kèm source VietMarket).
- “sửa hết 1 lần cho mình luôn xong mình fickback lại”.
- “h sửa lại cho tui nhanh” (sau khi cung cấp đề Java 31 trang và xác định không còn làm SOF309).

## 3. Phần code có AI hỗ trợ
- `WebConfig`, `AuthInterceptor`, `LogInterceptor`, `SecurityConfig`: phân quyền tập trung, log và cấu hình locale.
- `ProductController`, `ProductService`, `ProductRepository`, `product/list.html`: phân trang 6 sản phẩm, sort tên, giữ bộ lọc, xử lý trang ngoài phạm vi.
- `AdminReportController`, `OrderRepository`, `OrderDetailRepository`, `admin/reports.html`: tổng hợp ba báo cáo từ dữ liệu thật.
- `messages*.properties`, layout chung: hỗ trợ chuyển Việt/Anh cho menu và các nhãn đã dịch.
- `SystemStatusController`: JSON trạng thái ứng dụng.
- `database.sql`: bản snapshot mẫu, đổi schema và bỏ DROP TABLE; script chạy MySQL/H2 được giữ.

## 4. Vấn đề đã phát hiện
Cấu hình MySQL 3306 khác cổng 3307 của máy người dùng, seeder tắt hoặc bỏ qua khi đã có sản phẩm, cấu hình DB/cổng web không nhất quán, catalog 12 sản phẩm/trang chưa khớp yêu cầu 6, thiếu i18n và MVC interceptor, chưa có ba bảng thống kê riêng theo đề. Đây là kết quả review mã nguồn; không quy kết tất cả lỗi do AI tạo vì không có lịch sử tác giả từng dòng.

## 5. Refactor thủ công
AI đã hỗ trợ sửa các phần ở mục 3; chưa có bằng chứng sinh viên tự refactor. Sinh viên cần tự đọc, chạy thử, chỉnh sửa nếu cần và ghi chính xác tên file, thay đổi tự thực hiện và lý do ở phần này trước khi nộp.

## 6. Hạn chế của AI
Không thể đảm bảo code hoạt động chỉ từ review tĩnh. Bản này chưa build/test vì môi trường thiếu Maven và kết nối Maven Central; không có kết quả PASS mới. Cần xác minh trên Windows, MySQL và trình duyệt. Đề gốc là CareerPath/SQL Server; dự án thay bằng VietMarket/MySQL, cần xác nhận giảng viên. I18N chưa phủ toàn giao diện. Báo cáo thống kê không gồm sản phẩm bị xóa khỏi danh mục và chỉ tính đơn hoàn tất.

## 7. Checklist kiểm chứng trước nộp
- [ ] Maven package BUILD SUCCESS, mở /system/status.
- [ ] 50 sản phẩm mẫu, ảnh, chi tiết, lọc, 6 sản phẩm/trang, chuyển VI/EN.
- [ ] Guest thêm giỏ; checkout phải đăng nhập; kiểm tra validation và đơn hàng.
- [ ] Đăng nhập admin, quản lý dữ liệu, ba bảng báo cáo; thử tài khoản khác vào /admin/report.
- [ ] Kiểm tra console log, quyền sở hữu đơn, tài khoản khóa, email nếu đã cấu hình.
- [ ] Chụp minh chứng thực tế, ghi lỗi đã sửa và phần tự refactor.
