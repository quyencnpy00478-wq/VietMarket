# Đối chiếu Assignment Java — VietMarket

Nguồn: đề Phát triển web nâng cao cùng AI (Java), 31 trang. Đây là đối chiếu mã nguồn, không phải xác nhận đã chạy. Giữ nghiệp vụ mua bán và MySQL, không chuyển thành CareerPath/SQL Server. Cần xác nhận giảng viên chấp thuận hai thay đổi này.

| Mục | Hiện trạng theo mã nguồn | Kiểm chứng cần làm |
|---|---|---|
| Y1 MVC-01–04 | Spring MVC, HomeController, ProductController, Model, Thymeleaf, search, chi tiết, status JSON | Mở trang chủ, tìm kiếm, lọc, chi tiết |
| Y1 MVC-05–06 | DTO Form, validation, upload, redirect; checkout thay booking | Submit sai, kiểm tra thông báo và giữ dữ liệu; upload ảnh |
| Y1 MVC-07 | Shared fragments, messages_vi/en, LocaleChangeInterceptor; dịch menu chính, một số nhãn catalog, đăng nhập và báo cáo | Bấm EN/VI. Các nội dung động, form và màn hình còn lại chưa dịch hết |
| Y2 DATA-01–03 | database.sql (34 bảng từ snapshot mẫu), entity, repository, quản trị danh mục/sản phẩm/tài khoản/đơn hàng | Import vào schema mới nếu cần; xác minh Hibernate mapping và CRUD |
| Y2 QUERY-01–04 | Derived methods, JPQL tìm kiếm, truy vấn quan hệ, native SQL sẵn có | Kiểm tra dữ liệu trả về |
| Y2 DATA-05/QUERY-02 | 6 sản phẩm/trang, First/Previous/Next/Last, tổng số bản ghi, giá/tên/ngày/phổ biến, giữ bộ lọc | Thử page âm, quá lớn, tìm iPhone rồi chuyển trang |
| Y2 CART/BOOKING | Session cart, guest có thể thêm giỏ, đăng nhập để checkout, Order/OrderDetail, người mua/người bán xem đơn liên quan | Guest → cart → login → checkout → order → seller |
| Y2 ACCOUNT | Đăng ký/đăng nhập/đăng xuất/hồ sơ/đổi và quên mật khẩu | Thử tài khoản bị khóa và sở hữu dữ liệu |
| Y2 REPORT | /admin/report: doanh thu theo danh mục, top 10 khách, top 10 người bán; chỉ đơn COMPLETED, không gồm phí ship. Danh mục không gồm sản phẩm đã xóa | Tạo và hoàn tất đơn thử; đối chiếu SUM, COUNT, AVG, MIN, MAX |
| Y2 SECURITY | Spring Security giữ CSRF, AuthInterceptor bổ sung kiểm tra nhóm URL, LogInterceptor và log khi Security chặn | Guest/admin/customer/CSKH thử URL trái quyền; xem console |
| Y3 Mini Platform | Mã nguồn flow chính hiện hữu; giữ UI, dữ liệu 50 sản phẩm và script chạy | Chạy toàn bộ flow trên máy thật trước khi nộp |
| Y3 báo cáo AI | BAO_CAO_SU_DUNG_AI.md (bản nháp thực tế về các sửa đổi lần này) | Sinh viên bổ sung phần tự review, ảnh prompt và minh chứng thật |

## Điểm chưa hoàn thành/xác minh
- Không có Maven/dependency cache, MySQL server hoặc trình duyệt chạy thử trong môi trường chỉnh sửa. Không khẳng định BUILD SUCCESS hay test PASS.
- Chưa chuyển DB sang SQL Server; i18n chỉ triển khai trên một phần giao diện. Chưa chứng minh báo cáo, chức năng checkout hoặc quyền sở hữu bằng chạy thực tế.
- Scheduled Task nhắc lịch là phần mở rộng của đề; không thêm chức năng giả vào nghiệp vụ mua bán. OAuth/email cần cấu hình thật.
