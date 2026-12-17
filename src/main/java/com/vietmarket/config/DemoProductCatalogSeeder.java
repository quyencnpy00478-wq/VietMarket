package com.vietmarket.config;

import com.vietmarket.entity.*;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

@Component
@Order(50)
@RequiredArgsConstructor
@Slf4j
public class DemoProductCatalogSeeder implements CommandLineRunner {
    private final ProductRepository productRepository;
    private final ProductInformationRepository informationRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${vietmarket.demo-products.enabled:false}")
    private boolean enabled;

    @Value("${vietmarket.test-accounts.password:Test@123456}")
    private String demoPassword;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) throws Exception {
        if (!enabled) return;

        User seller = userRepository.findByEmail("seller.demo@example.com").orElseGet(this::createSeller);
        if (!seller.isSeller() || !seller.isEnabled() || !"CUSTOMER".equals(seller.getRole().getName())) {
            log.warn("Bỏ qua catalog demo: tài khoản demo hiện tại không có quyền bán. Không tự thay đổi quyền tài khoản.");
            return;
        }

        var categories = new HashMap<String, Category>();
        categoryRepository.findAll().forEach(category -> categories.put(category.getSlug(), category));
        int count = 0;
        int added = 0;
        try (var input = new BufferedReader(new InputStreamReader(
                new ClassPathResource("demo-catalog-50.tsv").getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = input.readLine()) != null) {
                String[] fields = line.split("\\t", -1);
                if (fields.length != 11 || !new ClassPathResource("static" + fields[10]).exists()) {
                    throw new IllegalStateException("Catalog demo thiếu dữ liệu hoặc ảnh.");
                }
                count++;
                if (productRepository.existsByDemoCatalogKey(fields[0])) continue;
                Category category = categories.computeIfAbsent(fields[2], slug ->
                        categoryRepository.save(new Category(fields[3], slug, fields[4], categories.size() + 1)));
                Product product = new Product();
                product.setDemoCatalogKey(fields[0]);
                product.setName(fields[1]);
                product.setCategory(category);
                product.setCondition(ProductCondition.valueOf(fields[5]));
                product.setPrice(new BigDecimal(fields[6]));
                product.setQuantity(Integer.parseInt(fields[7]));
                product.setDescription(fields[8]);
                product.setSeller(seller);
                product.setProvince(seller.getProvince());
                product.setFeatured(count <= 8);
                product.getImages().add(new ProductImage(product, fields[10], 0));
                productRepository.saveAndFlush(product);

                ProductInformation info = new ProductInformation();
                info.setProduct(product);
                info.getSpecifications().put("Thông số mẫu", fields[9]);
                informationRepository.save(info);
                added++;
            }
        }
        if (count != 50) throw new IllegalStateException("Catalog demo phải có đúng 50 sản phẩm.");
        log.info("Catalog demo: {} mã mẫu, thêm mới {}, giữ nguyên {} mã đã có.", count, added, count - added);
    }

    private User createSeller() {
        User seller = new User();
        seller.setFullName("VietMarket Demo Store");
        seller.setEmail("seller.demo@example.com");
        seller.setPhone("0900000010");
        seller.setPassword(passwordEncoder.encode(demoPassword));
        seller.setRole(roleRepository.findByName("CUSTOMER").orElseThrow());
        seller.setEnabled(true);
        seller.setSellingApproved(true);
        seller.setProvince("TP. Hồ Chí Minh");
        seller.setStoreName("VietMarket Official Store");
        seller.setBio("Gian hàng minh họa phục vụ trình diễn các chức năng của VietMarket.");
        return userRepository.save(seller);
    }
}
