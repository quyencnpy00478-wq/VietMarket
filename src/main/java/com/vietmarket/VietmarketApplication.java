package com.vietmarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class VietmarketApplication {

    public static void main(String[] args) {
        var context = SpringApplication.run(VietmarketApplication.class, args);
        int port = context.getEnvironment().getRequiredProperty("local.server.port", Integer.class);
        String address = context.getEnvironment().getProperty("server.address", "localhost");
        String host = switch (address) {
            case "0.0.0.0", "::" -> "localhost";
            default -> address.contains(":") ? "[" + address + "]" : address;
        };
        System.out.println("""
                ============================================================
                  VIETMARKET đã khởi động!
                  Mở trình duyệt: http://%s:%d
                  Mở trang quản trị bằng tài khoản Admin đã được cấu hình.
                  Tài khoản khách hàng đăng nhập được ngay sau khi đăng ký.
                ============================================================
                """.formatted(host, port));
    }
}
