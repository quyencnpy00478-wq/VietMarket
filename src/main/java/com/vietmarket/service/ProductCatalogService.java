package com.vietmarket.service;

import com.vietmarket.entity.OrderStatus;
import com.vietmarket.entity.Product;
import com.vietmarket.entity.ProductInformation;
import com.vietmarket.entity.ProductStatus;
import com.vietmarket.entity.ProductVariant;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.repository.OrderDetailRepository;
import com.vietmarket.repository.ProductInformationRepository;
import com.vietmarket.repository.ProductVariantRepository;
import com.vietmarket.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductCatalogService {
    public record ProductStats(double rating, long reviews, long sold) {}
    public record ProductIntroduction(String overview, String additionalDescription) {}

    private final ProductInformationRepository informationRepository;
    private final ProductVariantRepository variantRepository;
    private final ReviewRepository reviewRepository;
    private final OrderDetailRepository orderDetailRepository;

    public Map<Long, ProductStats> statsFor(List<Product> products) {
        if (products.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = products.stream().map(Product::getId).distinct().toList();
        Map<Long, ProductStats> result = new HashMap<>();
        ids.forEach(id -> result.put(id, new ProductStats(0, 0, 0)));
        reviewRepository.summarizeProducts(ids).forEach(rating -> result.put(
                rating.getProductId(), new ProductStats(rating.getAverage(), rating.getReviewCount(), 0)));
        orderDetailRepository.summarizeSales(ids, OrderStatus.COMPLETED).forEach(sales ->
                result.computeIfPresent(sales.getProductId(), (id, stats) ->
                        new ProductStats(stats.rating(), stats.reviews(), sales.getUnits())));
        return result;
    }

    public ProductIntroduction introductionFor(Product product) {
        if (product.getDescription() == null || product.getDescription().isBlank()) {
            return new ProductIntroduction(null, null);
        }

        String description = product.getDescription().strip();
        BreakIterator sentences = BreakIterator.getSentenceInstance(Locale.forLanguageTag("vi"));
        sentences.setText(description);
        List<String> overview = new ArrayList<>();
        int end = sentences.first();
        while (end < description.length() && overview.size() < 5) {
            int start = end;
            end = sentences.next();
            String sentence = description.substring(start, end).strip();
            if (end == description.length() && !sentence.matches("(?s).*[.!?…][”\"]?$")) {
                sentence += ".";
            }
            overview.add(sentence);
        }

        if (overview.size() < 3) {
            overview.add("Danh mục của " + product.getName() + " là " + product.getCategory().getName() + ".");
        }
        if (overview.size() < 3) {
            overview.add("Tình trạng được người bán ghi nhận là " + product.getCondition().getLabel() + ".");
        }

        String additional = end < description.length() ? description.substring(end).strip() : null;
        return new ProductIntroduction(String.join(" ", overview), additional);
    }

    public ProductInformation informationFor(Long productId) {
        return informationRepository.findById(productId).orElseGet(ProductInformation::new);
    }

    public List<ProductVariant> variantsFor(Long productId) {
        return variantRepository.findVisibleOptions(productId, ProductStatus.HIDDEN);
    }

    public Long selectedItem(Long productId, Long variantId) {
        List<ProductVariant> options = variantsFor(productId);
        if (variantId == null) {
            if (options.isEmpty()) {
                return productId;
            }
            throw new BusinessException("Hãy mở trang sản phẩm và chọn phân loại.");
        }
        return options.stream()
                .filter(variant -> variant.getId().equals(variantId))
                .findFirst()
                .map(variant -> variant.getItem().getId())
                .orElseThrow(() -> new BusinessException("Phân loại sản phẩm không hợp lệ."));
    }
}
