package com.vietmarket.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Sample-data seeding has been intentionally removed from local startup.
 * Minimal system configuration (roles & FIRST_ADMIN_ASSIGNED) is handled before
 * web startup by {@link LocalDatabaseResetter}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    @Override
    public void run(String... args) {
        log.debug("DataInitializer: không nạp dữ liệu mẫu; cấu hình tối thiểu được quản lý bởi LocalDatabaseResetter.");
    }
}
