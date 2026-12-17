package com.vietmarket.service;

import com.vietmarket.exception.BusinessException;
import com.vietmarket.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductGallery {
    private static final int MAX_IMAGES = 8;
    private static final long MAX_BATCH_BYTES = 28L * 1024 * 1024;
    private final FileStorageUtil storage;

    @Value("${vietmarket.upload-dir:uploads}")
    private String uploadDir;

    public String save(String existing, List<MultipartFile> files, String order, List<String> uploaded) {
        List<String> urls = existing == null ? List.of() : existing.lines().map(String::strip)
                .filter(url -> !url.isBlank()).toList();
        List<MultipartFile> images = files == null ? List.of() : files.stream()
                .filter(Objects::nonNull).filter(file -> !file.isEmpty()).toList();
        if (urls.size() + images.size() > MAX_IMAGES) {
            throw new BusinessException("Mỗi sản phẩm có tối đa 8 ảnh.");
        }
        if (images.stream().mapToLong(MultipartFile::getSize).sum() > MAX_BATCH_BYTES) {
            throw new BusinessException("Tổng dung lượng ảnh mới không được vượt quá 28 MB.");
        }
        urls.forEach(this::validateUrl);
        var sequence = new LinkedHashSet<String>();
        for (int i = 0; i < urls.size(); i++) sequence.add("s" + i);
        for (int i = 0; i < images.size(); i++) sequence.add("n" + i);
        List<String> requested = order == null || order.isBlank() ? new ArrayList<>(sequence)
                : List.of(order.split(",", -1));
        if (requested.size() != sequence.size() || !new LinkedHashSet<>(requested).equals(sequence)) {
            throw new BusinessException("Thứ tự ảnh không hợp lệ. Vui lòng chọn lại ảnh mới.");
        }
        for (MultipartFile image : images) {
            try {
                storage.validateImage(image);
            } catch (IOException ex) {
                throw new BusinessException("Ảnh " + image.getOriginalFilename() + ": " + ex.getMessage());
            }
        }
        for (MultipartFile image : images) {
            try {
                uploaded.add(storage.store(image, "products", uploadDir));
            } catch (IOException ex) {
                log.warn("Không thể ghi ảnh sản phẩm", ex);
                throw new BusinessException("Không thể lưu ảnh " + image.getOriginalFilename() + ". Vui lòng chọn lại ảnh.");
            }
        }
        return String.join("\n", requested.stream().map(key -> {
            int index = Integer.parseInt(key.substring(1));
            return key.startsWith("s") ? urls.get(index) : uploaded.get(index);
        }).distinct().toList());
    }

    private void validateUrl(String url) {
        try {
            URI address = URI.create(url);
            boolean web = ("https".equalsIgnoreCase(address.getScheme()) || "http".equalsIgnoreCase(address.getScheme()))
                    && address.getHost() != null && address.getUserInfo() == null;
            boolean local = address.getScheme() == null && address.getRawAuthority() == null
                    && (url.startsWith("/images/") || url.startsWith("/uploads/"))
                    && !address.getPath().contains("..");
            if (url.length() <= 500 && (web || local)) return;
        } catch (IllegalArgumentException ex) {
            // Return a field-level message instead of the URI parser exception.
        }
        throw new BusinessException("Đường dẫn ảnh phải là URL HTTP(S) hoặc ảnh sản phẩm VietMarket.");
    }

    public void discard(List<String> uploaded) {
        for (String url : uploaded) {
            try {
                Files.deleteIfExists(Path.of(uploadDir, "products", url.substring(url.lastIndexOf('/') + 1)));
            } catch (IOException ex) {
                log.warn("Không thể dọn tệp ảnh sau khi lưu sản phẩm thất bại", ex);
            }
        }
    }
}
