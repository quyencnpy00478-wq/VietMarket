package com.vietmarket.config;

import com.vietmarket.entity.Role;
import com.vietmarket.entity.SystemState;
import com.vietmarket.repository.RoleRepository;
import com.vietmarket.repository.SystemStateRepository;
import com.vietmarket.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * Automatically resets all local application data on every startup BEFORE the web server
 * accepts any HTTP requests, leaving only minimal system configuration (roles & FIRST_ADMIN_ASSIGNED=false).
 */
@Component
@DependsOn("entityManagerFactory")
@RequiredArgsConstructor
@Slf4j
public class LocalDatabaseResetter {

    private static final List<String> ORDERED_TABLES = List.of(
            "spring_session_attributes",
            "spring_session",
            "admin_audit_logs",
            "seller_application_histories",
            "seller_application_products",
            "seller_applications",
            // --- Bảng CSKH (xóa con trước, cha sau để không vướng khóa ngoại) ---
            "ticket_attachments",
            "ticket_messages",
            "ticket_assignments",
            "ticket_history",
            "refund_requests",
            "return_requests",
            "complaints",
            "customer_notes",
            "support_tickets",
            "faq",
            "ticket_categories",
            "messages",
            "conversations",
            "exchange_items",
            "exchange_requests",
            "reviews",
            "order_details",
            "orders",
            "favorites",
            "notifications",
            "product_reports",
            "product_information",
            "product_variants",
            "product_images",
            "products",
            "addresses",
            "categories",
            "users",
            "roles",
            "system_states"
    );

    private final DataSource dataSource;
    private final RoleRepository roleRepository;
    private final SystemStateRepository systemStateRepository;
    private final UserRepository userRepository;
    private final PlatformTransactionManager transactionManager;

    @Value("${vietmarket.local-reset.enabled:false}")
    private boolean localResetEnabled;

    @Value("${vietmarket.local-reset.expected-schema:vietmarket}")
    private String expectedSchema;

    @PostConstruct
    public void onStartup() {
        if (!localResetEnabled) {
            log.info("VIETMARKET local auto-reset is disabled (preserving existing data). Ensuring minimal system config...");
            ensureMinimalConfigPreservingData();
            return;
        }
        resetDatabaseAndSeedMinimal(true);
    }

    /**
     * Executes full transactional data wipe across all application tables and recreates
     * only minimal required roles and system state.
     */
    public void resetDatabaseAndSeedMinimal(boolean requireLocalMysql) {
        try (Connection conn = dataSource.getConnection()) {
            String jdbcUrl = safeLower(conn.getMetaData().getURL());
            boolean isMysql = jdbcUrl.startsWith("jdbc:mysql:") || jdbcUrl.startsWith("jdbc:mariadb:");

            if (requireLocalMysql) {
                verifyLocalMysqlTarget(conn, jdbcUrl, isMysql);
            }

            List<String> tablesToClear = collectTablesToClear(conn, isMysql);
            deleteAllTablesAtomically(conn, tablesToClear, isMysql);
        } catch (Exception ex) {
            String msg = "KHONG THE RESET DATABASE LOCAL '" + expectedSchema + "' KHI KHOI DONG: " + ex.getMessage();
            log.error(msg, ex);
            throw new IllegalStateException(msg, ex);
        }

        seedMinimalConfigFresh();
        log.info("============================================================");
        log.info("VIETMARKET LOCAL RESET HOAN TAT:");
        log.info("  - Da xoa toan bo du lieu cu trong schema '{}'.", expectedSchema);
        log.info("  - Da khoi tao vai tro toi thieu: ADMIN, CUSTOMER, CUSTOMER_SERVICE.");
        log.info("  - Tai khoan khach hang dang nhap duoc ngay sau khi dang ky.");
        log.info("============================================================");
    }

    private void verifyLocalMysqlTarget(Connection conn, String jdbcUrl, boolean isMysql) throws SQLException {
        if (!isMysql || !isLocalJdbcHost(jdbcUrl)) {
            throw new IllegalStateException(
                    "Tu dong xoa du lieu chi duoc phep tren MySQL/MariaDB local (localhost / 127.0.0.1). URL hien tai: " + jdbcUrl);
        }

        String currentSchema;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT DATABASE()")) {
            currentSchema = rs.next() ? rs.getString(1) : null;
        }
        if (currentSchema == null || !currentSchema.equalsIgnoreCase(expectedSchema)) {
            throw new IllegalStateException(
                    "Database dang ket noi la '" + currentSchema + "', khong khop schema local bat buoc '" + expectedSchema + "'.");
        }
    }

    private boolean isLocalJdbcHost(String jdbcUrl) {
        return jdbcUrl.contains("//localhost:")
                || jdbcUrl.contains("//localhost/")
                || jdbcUrl.contains("//127.0.0.1:")
                || jdbcUrl.contains("//127.0.0.1/");
    }

    private List<String> collectTablesToClear(Connection conn, boolean isMysql) throws SQLException {
        Map<String, String> existingTablesByLower = new LinkedHashMap<>();
        if (isMysql) {
            String sql = "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE'";
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    String name = rs.getString(1);
                    existingTablesByLower.put(name.toLowerCase(Locale.ROOT), name);
                }
            }
        } else {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(conn.getCatalog(), "PUBLIC", "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    existingTablesByLower.put(name.toLowerCase(Locale.ROOT), name);
                }
            }
        }

        List<String> ordered = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        // Delete unknown extra tables first in case they have FKs to core tables
        for (Map.Entry<String, String> entry : existingTablesByLower.entrySet()) {
            if (!ORDERED_TABLES.contains(entry.getKey())) {
                ordered.add(entry.getValue());
                seen.add(entry.getKey());
            }
        }
        for (String lowerName : ORDERED_TABLES) {
            String actual = existingTablesByLower.get(lowerName);
            if (actual != null && seen.add(lowerName)) {
                ordered.add(actual);
            }
        }
        return ordered;
    }

    private void deleteAllTablesAtomically(Connection conn, List<String> tables, boolean isMysql) throws SQLException {
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            if (isMysql) {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET FOREIGN_KEY_CHECKS = 0");
                }
            } else {
                try (Statement st = conn.createStatement()) {
                    st.execute("SET REFERENTIAL_INTEGRITY FALSE");
                }
            }

            try (Statement st = conn.createStatement()) {
                for (String table : tables) {
                    String quoted = isMysql ? "`" + table.replace("`", "") + "`" : "\"" + table.replace("\"", "") + "\"";
                    st.executeUpdate("DELETE FROM " + quoted);
                }
            }

            conn.commit();
        } catch (Exception ex) {
            try {
                conn.rollback();
            } catch (SQLException suppressed) {
                ex.addSuppressed(suppressed);
            }
            throw ex;
        } finally {
            try (Statement st = conn.createStatement()) {
                if (isMysql) {
                    st.execute("SET FOREIGN_KEY_CHECKS = 1");
                } else {
                    st.execute("SET REFERENTIAL_INTEGRITY TRUE");
                }
            } catch (SQLException ignored) {
            }
            try {
                conn.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    private void seedMinimalConfigFresh() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            ensureRole("ADMIN", "Quản trị viên hệ thống");
            ensureRole("CUSTOMER", "Khách hàng mua và bán");
            ensureRole("CUSTOMER_SERVICE", "Nhân viên chăm sóc khách hàng");
            systemStateRepository.save(new SystemState(SystemState.KEY_FIRST_ADMIN_ASSIGNED, "false"));
        });
    }

    private void ensureMinimalConfigPreservingData() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            ensureRole("ADMIN", "Quản trị viên hệ thống");
            ensureRole("CUSTOMER", "Khách hàng mua và bán");
            ensureRole("CUSTOMER_SERVICE", "Nhân viên chăm sóc khách hàng");
            userRepository.restoreApprovedSellers();
            var legacyIds = java.util.stream.Stream.of("USER", "SELLER")
                    .map(roleRepository::findByName).flatMap(java.util.Optional::stream)
                    .map(Role::getId).toList();
            if (!legacyIds.isEmpty()) {
                userRepository.migrateCustomerRoles(roleRepository.findByName("CUSTOMER").orElseThrow(), legacyIds);
            }
            int activated = userRepository.activatePendingCustomers();
            if (activated > 0) {
                log.info("Đã kích hoạt {} tài khoản khách hàng chờ duyệt từ phiên bản trước.", activated);
            }
            if (systemStateRepository.findById(SystemState.KEY_FIRST_ADMIN_ASSIGNED).isEmpty()) {
                boolean hasUsers = userRepository.count() > 0;
                systemStateRepository.save(new SystemState(SystemState.KEY_FIRST_ADMIN_ASSIGNED, hasUsers ? "true" : "false"));
            }
        });
    }

    private void ensureRole(String name, String description) {
        if (roleRepository.findByName(name).isEmpty()) {
            roleRepository.save(new Role(name, description));
        }
    }

    private String safeLower(String val) {
        return val == null ? "" : val.toLowerCase(Locale.ROOT);
    }
}

