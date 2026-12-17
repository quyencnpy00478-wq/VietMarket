package com.vietmarket.service;

import com.vietmarket.entity.Favorite;
import com.vietmarket.entity.Product;
import com.vietmarket.entity.User;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.FavoriteRepository;
import com.vietmarket.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Nghiệp vụ sản phẩm yêu thích. */
@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ProductRepository productRepository;

    /** Bật/tắt yêu thích. @return true nếu vừa thêm, false nếu vừa bỏ. */
    @Transactional
    public boolean toggle(User user, Long productId) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Sản phẩm không tồn tại"));

        var existing = favoriteRepository.findByUserIdAndProductId(user.getId(), productId);
        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            return false;
        }
        favoriteRepository.save(new Favorite(user, p));
        return true;
    }

    public List<Favorite> ofUser(Long userId) {
        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public boolean isFavorite(Long userId, Long productId) {
        return favoriteRepository.existsByUserIdAndProductId(userId, productId);
    }

    public long countOf(Long userId) {
        return favoriteRepository.countByUserId(userId);
    }
}
