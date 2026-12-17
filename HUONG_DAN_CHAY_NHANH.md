# VietMarket — Phát triển web nâng cao cùng AI (Java)

Xem `DOI_CHIEU_Y1_Y2_Y3.md` và `BAO_CAO_SU_DUNG_AI.md`. Bản này giữ MySQL và nghiệp vụ mua bán; cần xác nhận giảng viên cho phép thay đề tài và DB.

## Chạy bằng MySQL (Windows / VS Code)
1. Giải nén toàn bộ ZIP vào thư mục mới. Mở thư mục VietMarket chứa pom.xml.
2. Dừng bản web cũ bằng Ctrl+C. Bật dịch vụ MySQL96 (cổng 3307). Cần Java 21, Maven và kết nối tải dependency nếu chưa có cache.
3. Bấm CHAY_WEB_MYSQL.cmd hoặc trong PowerShell chạy:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\chay_vietmarket_mysql_moi.ps1
```

4. Nhập mật khẩu root MySQL của máy. Sau khi log báo VIETMARKET đã khởi động, vào http://127.0.0.1:8081/products. Database mặc định: vietmarket_demo50_vscode. Không cần import SQL.
5. Nếu MySQL dùng 3306, truyền `-MySqlPort 3306`. Nếu 8081 bận, dùng `-WebPort 8082`. Nếu cần dùng schema cũ vietmarket, truyền `-Database vietmarket` (nên sao lưu trước khi Hibernate cập nhật schema). Không tự dò hay xóa schema khác.

## Chạy dự phòng khi MySQL lỗi
Bấm CHAY_WEB_DEMO.cmd hoặc chạy:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\chay_vietmarket_mysql_moi.ps1 -Demo
```

H2 chạy trong RAM, không kết nối MySQL, không cần mật khẩu MySQL. Dữ liệu phát sinh trong phiên demo sẽ mất khi dừng. Vẫn cần Maven/Java và các dependency. Hai chế độ không chạy đồng thời trên cùng cổng.

## Tài khoản phát triển
| Email | Vai trò |
|---|---|
| admin@example.com | Admin |
| customer1@example.com | Khách hàng |
| customer2@example.com | Khách hàng |
| support@example.com | CSKH |
| seller.demo@example.com | Người bán mẫu |

Mật khẩu mặc định của tài khoản mới là `Test@123456`. Tài khoản đã tồn tại không bị đổi mật khẩu. Không dùng mật khẩu mẫu hoặc chế độ demo trên Internet. Nếu đã lưu ảnh upload ở bản cũ, cần sao chép thư mục uploads-demo50-vscode sang bản mới (không ghi đè ảnh mới).

## Kiểm thử
- JUnit: bấm KIEM_THU_JUNIT.cmd hoặc `mvn test` tại thư mục chính. Bộ test hiện hữu và test Interceptor bổ sung. Kết quả thực tế: target/surefire-reports.
- Selenium + TestNG: chạy web trước, mở Terminal khác, bấm KIEM_THU_SELENIUM.cmd hoặc `mvn -f e2e/pom.xml test`. Chrome cần được cài đặt; Selenium Manager cần có driver tương thích (có thể cần Internet). Mã test: e2e/src/test/java/com/vietmarket/e2e/VietMarketBrowserTest.java. Hai test: đăng nhập và mở hồ sơ; tìm iPhone 15 và mở chi tiết. Báo cáo: e2e/target/surefire-reports. Nên chạy trên H2 demo mới để dữ liệu ổn định. Nếu cổng khác, thêm `"-DbaseUrl=http://127.0.0.1:8082"`. Nếu mật khẩu customer1 đã đổi, đặt TEST_ACCOUNT_PASSWORD trước khi chạy test.

## Những thay đổi và giới hạn xác minh
- MySQL 3307, database vietmarket_demo50_vscode, web 8081 thống nhất. Cấu hình mặc định và script đều có thể điều chỉnh; mật khẩu không ghi vào file.
- Nạp những mã SP001–SP050 chưa có, không cập nhật sản phẩm đã tồn tại theo mã. Mã bị xóa sẽ được thêm lại ở lần khởi động nếu seeder bật. Mã mẫu đã bị ẩn/hết hàng không bị tự bật lại. Nếu tài khoản seller mẫu bị khóa hoặc mất quyền bán, seeder ghi cảnh báo và không thay đổi quyền. Với database sạch, 50 sản phẩm được tạo với trạng thái AVAILABLE theo entity.
- Không tự reset dữ liệu. Không tự import dump. File `database.sql` tạo schema mẫu riêng `vietmarket_java_sample` và không có DROP TABLE. Chỉ import một lần vào schema mới, không dùng --force. Không cần import để chạy bằng script mặc định.
- Tắt seeder demo và tài khoản test trong profile prod; môi trường test JUnit không tự thêm 50 sản phẩm.
- Script không gọi Maven clean, kiểm tra cổng trước khi chạy, có phương án H2. Không tự dừng tiến trình Java khác.
- Các ảnh và log minh chứng cũ được giữ nguyên, không phải kết quả kiểm thử bản sửa. Không tuyên bố các test mới đã PASS. Môi trường sửa có Java 21 nhưng không có Maven, không truy cập được Maven Central, không có MySQL Windows hay Chrome để chạy ứng dụng thực tế. Cần chạy thử trên máy người dùng.
- Google OAuth và gửi email cần thông tin cấu hình hợp lệ; không thể xác minh qua file ZIP.
