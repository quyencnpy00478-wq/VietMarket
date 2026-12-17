# VietMarket — Phát triển web nâng cao cùng AI (Java)

Website mua bán và trao đổi hàng hóa, Java 21 / Spring Boot 3.3.5 / Thymeleaf / JPA / MySQL.

- Chạy: xem `HUONG_DAN_CHAY_NHANH.md`, bấm `CHAY_WEB_MYSQL.cmd` hoặc `CHAY_WEB_DEMO.cmd`.
- Web: http://127.0.0.1:8081; danh sách `/products`, trạng thái `/system/status`, báo cáo admin `/admin/report`.
- Nộp bài: source code, `database.sql`, `BAO_CAO_SU_DUNG_AI.md`.
- Đối chiếu yêu cầu và phần chưa xác minh: `DOI_CHIEU_Y1_Y2_Y3.md`.
- MySQL mặc định: 3307; schema `vietmarket_demo50_vscode`. Không cần nhập dump để chạy, Hibernate cập nhật schema và seeder bổ sung mã còn thiếu.
- `database.sql`: snapshot mẫu MySQL từ bản trước, đã đổi sang schema mới `vietmarket_java_sample` và bỏ DROP TABLE. Không dùng để ghi đè dữ liệu hiện có. Chỉ import một lần vào schema chưa có bảng, rồi chạy script với `-Database vietmarket_java_sample` nếu muốn dùng dữ liệu đó.
- H2 demo: dữ liệu trong RAM, mất khi dừng. Không dùng tài khoản mẫu trên Internet.
- JUnit và Selenium/TestNG là công cụ kiểm tra tùy chọn, không phải nội dung bắt buộc của môn này.

Giữ nghiệp vụ VietMarket và MySQL theo dự án hiện tại; đề gốc mô tả CareerPath và SQL Server, cần giảng viên chấp thuận thay thế. Chưa chạy build/test bản mới do thiếu Maven/dependency trong môi trường chỉnh sửa.
