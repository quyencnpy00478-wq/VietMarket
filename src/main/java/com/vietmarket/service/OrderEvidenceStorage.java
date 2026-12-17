package com.vietmarket.service;

import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
@Slf4j
public class OrderEvidenceStorage {
    private final Path directory;

    public OrderEvidenceStorage(@Value("${vietmarket.order-evidence-dir:private/order-evidence}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > 10L * 1024 * 1024) {
            throw new BusinessException("Vui lòng tải video MP4 hoặc WebM tối đa 10 MB.");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            String extension = extension(header);
            String key = UUID.randomUUID() + extension;
            Path path = directory.resolve(key);
            Files.createDirectories(directory);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ex) {
                            log.warn("Không xóa được video của giao dịch đã hủy: {}", key);
                        }
                    }
                }
            });
            try (var output = Files.newOutputStream(path, java.nio.file.StandardOpenOption.CREATE_NEW,
                    java.nio.file.StandardOpenOption.WRITE)) {
                output.write(header);
                input.transferTo(output);
            }
            return key;
        } catch (IOException ex) {
            throw new BusinessException("Không lưu được video. Vui lòng thử lại.");
        }
    }

    public Resource open(String key) {
        if (key == null || !key.matches("[a-f0-9-]{36}\\.(mp4|webm)")) {
            throw new NotFoundException("Không tìm thấy video minh chứng.");
        }
        Path path = directory.resolve(key);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("Không tìm thấy video minh chứng.");
        }
        return new FileSystemResource(path);
    }

    public MediaType contentType(String key) {
        return MediaType.parseMediaType(key.endsWith(".mp4") ? "video/mp4" : "video/webm");
    }

    private String extension(byte[] header) {
        if (header.length == 12) {
            if (header[4] == 'f' && header[5] == 't' && header[6] == 'y' && header[7] == 'p') {
                return ".mp4";
            }
            if ((header[0] & 255) == 0x1a && (header[1] & 255) == 0x45
                    && (header[2] & 255) == 0xdf && (header[3] & 255) == 0xa3) {
                return ".webm";
            }
        }
        throw new BusinessException("Tệp minh chứng phải là video MP4 hoặc WebM.");
    }
}
