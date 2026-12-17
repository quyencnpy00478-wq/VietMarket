package com.vietmarket.service;

import com.vietmarket.entity.Category;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.CategoryRepository;
import com.vietmarket.repository.ProductRepository;
import com.vietmarket.repository.SellerApplicationProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Nghiệp vụ danh mục sản phẩm. */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final SellerApplicationProductRepository sellerApplicationProductRepository;

    public List<Category> findAllActive() {
        return categoryRepository.findByActiveTrueOrderBySortOrderAsc();
    }

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public Category findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
    }

    @Transactional
    public Category create(String name, String icon) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.length() < 2) {
            throw new BusinessException("Tên danh mục phải có ít nhất 2 ký tự");
        }
        if (categoryRepository.existsByName(trimmed)) {
            throw new BusinessException("Danh mục \"" + trimmed + "\" đã tồn tại");
        }
        String slug = toSlug(trimmed);
        Category c = new Category(trimmed, slug, icon == null || icon.isBlank() ? "bi-grid" : icon, 99);
        return categoryRepository.save(c);
    }

    @Transactional
    public Category update(Long id, String name, String icon) {
        Category c = findById(id);
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.length() < 2) {
            throw new BusinessException("Tên danh mục phải có ít nhất 2 ký tự");
        }
        if (!trimmed.equals(c.getName()) && categoryRepository.existsByName(trimmed)) {
            throw new BusinessException("Danh mục \"" + trimmed + "\" đã tồn tại");
        }
        c.setName(trimmed);
        c.setIcon(icon == null || icon.isBlank() ? c.getIcon() : icon);
        return categoryRepository.save(c);
    }

    /** Xóa danh mục - chặn nếu còn sản phẩm hoặc hồ sơ đăng ký người bán tham chiếu. */
    @Transactional
    public void delete(Long id) {
        Category c = findById(id);
        long count = productRepository.countByCategoryId(id);
        if (count > 0) {
            throw new BusinessException("Không thể xóa: còn " + count + " sản phẩm trong danh mục này");
        }
        long appProdCount = sellerApplicationProductRepository.countByCategoryId(id);
        if (appProdCount > 0) {
            throw new BusinessException("Không thể xóa: danh mục đang được tham chiếu trong " + appProdCount + " sản phẩm của hồ sơ người bán");
        }
        categoryRepository.delete(c);
    }

    /** Chuyển "Điện thoại" thành "dien-thoai" (bỏ dấu tiếng Việt). */
    public static String toSlug(String input) {
        String normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace("đ", "d").replace("Đ", "D");
        return normalized.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-");
    }
}
