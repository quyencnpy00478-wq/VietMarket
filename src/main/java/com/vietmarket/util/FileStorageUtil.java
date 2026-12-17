package com.vietmarket.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Tiện ích lưu file upload (ảnh sản phẩm, ảnh đại diện).
 * Chỉ chấp nhận ảnh, đổi tên ngẫu nhiên để tránh trùng và tránh path traversal.
 */
@Component
public class FileStorageUtil {

    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "gif", "webp");
    public static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024; // 10MB

    /**
     * Kiểm tra file ảnh hợp lệ trước khi lưu.
     */
    public void validateImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return;
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new IOException("Ảnh tải lên vượt quá giới hạn 10MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            ext = original.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED.contains(ext)) {
            throw new IOException("Chỉ chấp nhận ảnh định dạng JPG, JPEG, PNG, GIF hoặc WEBP");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank() && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new IOException("Tệp tải lên không phải định dạng ảnh hợp lệ");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] signature = input.readNBytes(12);
            boolean valid = switch (ext) {
                case "jpg", "jpeg" -> startsAt(signature, 0, 0xff, 0xd8, 0xff);
                case "png" -> startsAt(signature, 0, 0x89, 'P', 'N', 'G', 13, 10, 26, 10);
                case "gif" -> startsAt(signature, 0, 'G', 'I', 'F', '8', '7', 'a')
                        || startsAt(signature, 0, 'G', 'I', 'F', '8', '9', 'a');
                case "webp" -> startsAt(signature, 0, 'R', 'I', 'F', 'F')
                        && startsAt(signature, 8, 'W', 'E', 'B', 'P');
                default -> false;
            };
            if (!valid) throw new IOException("Nội dung tệp không khớp định dạng ảnh");
        }
    }

    private boolean startsAt(byte[] signature, int offset, int... bytes) {
        if (signature.length < offset + bytes.length) return false;
        for (int i = 0; i < bytes.length; i++) {
            if (Byte.toUnsignedInt(signature[offset + i]) != bytes[i]) return false;
        }
        return true;
    }

    /**
     * Lưu file vào thư mục con (ví dụ "products" hoặc "avatars").
     * @return đường dẫn URL tương đối, ví dụ /uploads/products/abc.jpg
     */
    public String store(MultipartFile file, String subDir, String uploadDir) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        validateImage(file);
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = original.substring(dot + 1).toLowerCase(Locale.ROOT);

        Path dir = Paths.get(uploadDir, subDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = dir.resolve(filename);

        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return "/uploads/" + subDir + "/" + filename;
    }
}
