package com.vietmarket.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Bảng ticket_attachments: ảnh/video minh chứng đính kèm ticket hoặc khiếu nại. */
@Entity
@Table(name = "ticket_attachments", indexes = {
        @Index(name = "idx_tatt_ticket", columnList = "ticket_id")
})
@Getter
@Setter
@NoArgsConstructor
public class TicketAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id")
    private TicketMessage message;

    @Column(name = "file_url", nullable = false, length = 500)
    private String fileUrl;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /** Ảnh hay video? Dùng để quyết định thẻ <img> hay <video> trên giao diện. */
    public boolean isImage() {
        String ct = contentType == null ? "" : contentType.toLowerCase();
        if (ct.startsWith("image/")) {
            return true;
        }
        String url = fileUrl == null ? "" : fileUrl.toLowerCase();
        return url.endsWith(".jpg") || url.endsWith(".jpeg") || url.endsWith(".png")
                || url.endsWith(".gif") || url.endsWith(".webp");
    }
}
