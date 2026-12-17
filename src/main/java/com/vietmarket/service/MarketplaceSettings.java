package com.vietmarket.service;

import com.vietmarket.entity.SystemState;
import com.vietmarket.repository.SystemStateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Quản lý cấu hình công khai toàn sàn VietMarket lưu trong bảng system_states.
 */
@Service
@RequiredArgsConstructor
public class MarketplaceSettings {
    private static final String PHONE = "MARKETPLACE_SUPPORT_PHONE";
    private static final String EMAIL = "MARKETPLACE_SUPPORT_EMAIL";
    private static final String CONTACT_ADDRESS = "MARKETPLACE_CONTACT_ADDRESS";
    private static final String ANNOUNCEMENT = "MARKETPLACE_ANNOUNCEMENT";
    private static final String ANNOUNCEMENT_ENABLED = "MARKETPLACE_ANNOUNCEMENT_ENABLED";
    private static final String MAP_EMBED_URL = "MARKETPLACE_MAP_EMBED_URL";

    private static final Pattern PHONE_FORMAT = Pattern.compile("[+0-9 ()-]{6,24}");
    private static final Pattern EMAIL_FORMAT = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern IFRAME_SRC_PATTERN = Pattern.compile("src\\s*=\\s*[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE);

    private final SystemStateRepository states;

    public record PublicSettings(
            String phone,
            String email,
            String contactAddress,
            String announcement,
            boolean announcementEnabled,
            String mapEmbedUrl
    ) {
        public boolean showAnnouncement() {
            return announcementEnabled && announcement != null && !announcement.isBlank();
        }

        public boolean hasMapConfigured() {
            return (mapEmbedUrl != null && !mapEmbedUrl.isBlank())
                    || (contactAddress != null && !contactAddress.isBlank());
        }

        public String resolvedMapEmbedUrl() {
            if (mapEmbedUrl != null && !mapEmbedUrl.isBlank()) {
                return mapEmbedUrl;
            }
            if (contactAddress != null && !contactAddress.isBlank()) {
                String encoded = URLEncoder.encode(contactAddress.trim(), StandardCharsets.UTF_8);
                return "https://maps.google.com/maps?q=" + encoded + "&t=&z=15&ie=UTF8&iwloc=&output=embed";
            }
            return "";
        }

        public String directionsUrl() {
            if (contactAddress != null && !contactAddress.isBlank()) {
                String encoded = URLEncoder.encode(contactAddress.trim(), StandardCharsets.UTF_8);
                return "https://www.google.com/maps/dir/?api=1&destination=" + encoded;
            }
            if (mapEmbedUrl != null && !mapEmbedUrl.isBlank()) {
                return "https://www.google.com/maps/search/?api=1&query="
                        + URLEncoder.encode(extractQueryOrFallback(mapEmbedUrl), StandardCharsets.UTF_8);
            }
            return "";
        }

        public String openMapUrl() {
            if (contactAddress != null && !contactAddress.isBlank()) {
                String encoded = URLEncoder.encode(contactAddress.trim(), StandardCharsets.UTF_8);
                return "https://www.google.com/maps/search/?api=1&query=" + encoded;
            }
            if (mapEmbedUrl != null && !mapEmbedUrl.isBlank()) {
                return mapEmbedUrl.contains("output=embed")
                        ? mapEmbedUrl.replace("&output=embed", "").replace("?output=embed", "")
                        : "https://www.google.com/maps";
            }
            return "";
        }

        private static String extractQueryOrFallback(String url) {
            int qIndex = url.indexOf("q=");
            if (qIndex >= 0) {
                int end = url.indexOf('&', qIndex + 2);
                String raw = end > qIndex ? url.substring(qIndex + 2, end) : url.substring(qIndex + 2);
                if (!raw.isBlank()) {
                    return java.net.URLDecoder.decode(raw, StandardCharsets.UTF_8);
                }
            }
            return "VietMarket";
        }
    }

    public record SaveResult(boolean ok, String errorMessage) {}

    public PublicSettings publicSettings() {
        var values = states.findAllById(List.of(
                        PHONE, EMAIL, CONTACT_ADDRESS, ANNOUNCEMENT, ANNOUNCEMENT_ENABLED, MAP_EMBED_URL))
                .stream()
                .collect(Collectors.toMap(SystemState::getStateKey, SystemState::getStateValue));
        boolean enabled = !"false".equalsIgnoreCase(values.getOrDefault(ANNOUNCEMENT_ENABLED, "true"));
        return new PublicSettings(
                values.getOrDefault(PHONE, "1900 6868"),
                values.getOrDefault(EMAIL, ""),
                values.getOrDefault(CONTACT_ADDRESS, ""),
                values.getOrDefault(ANNOUNCEMENT, ""),
                enabled,
                values.getOrDefault(MAP_EMBED_URL, "")
        );
    }

    @Transactional
    public boolean savePublicSettings(String phone, String email, String announcement) {
        PublicSettings current = publicSettings();
        return savePublicSettings(phone, email, current.contactAddress(), announcement,
                true, current.mapEmbedUrl()).ok();
    }

    @Transactional
    public SaveResult savePublicSettings(String phone, String email, String contactAddress,
                                         String announcement, boolean announcementEnabled, String mapEmbedUrl) {
        String cleanPhone = phone == null ? "" : phone.strip();
        String cleanEmail = email == null ? "" : email.strip();
        String cleanAddress = contactAddress == null ? "" : contactAddress.strip();
        String cleanAnnouncement = announcement == null ? "" : announcement.strip();
        String cleanMap = normalizeGoogleMapEmbed(mapEmbedUrl);

        if (!PHONE_FORMAT.matcher(cleanPhone).matches() || cleanPhone.chars().noneMatch(Character::isDigit)) {
            return new SaveResult(false, "Số điện thoại CSKH không hợp lệ (6–24 ký tự số/dấu).");
        }
        if (cleanEmail.length() > 150 || (!cleanEmail.isEmpty() && !EMAIL_FORMAT.matcher(cleanEmail).matches())) {
            return new SaveResult(false, "Email CSKH không hợp lệ hoặc vượt quá 150 ký tự.");
        }
        if (cleanAddress.length() > 255) {
            return new SaveResult(false, "Địa chỉ liên hệ tối đa 255 ký tự.");
        }
        if (cleanAnnouncement.length() > 255) {
            return new SaveResult(false, "Thông báo toàn sàn tối đa 255 ký tự.");
        }
        if (cleanMap != null && cleanMap.length() > 1800) {
            return new SaveResult(false, "Đường dẫn nhúng Google Maps tối đa 1800 ký tự.");
        }
        if (mapEmbedUrl != null && !mapEmbedUrl.isBlank() && cleanMap == null) {
            return new SaveResult(false,
                    "Đường dẫn Google Maps không hợp lệ. Vui lòng dán Embed URL (https://www.google.com/maps/embed...) hoặc thẻ <iframe> từ Google Maps, hoặc để trống để tự tạo theo địa chỉ liên hệ.");
        }

        states.saveAll(List.of(
                new SystemState(PHONE, cleanPhone),
                new SystemState(EMAIL, cleanEmail),
                new SystemState(CONTACT_ADDRESS, cleanAddress),
                new SystemState(ANNOUNCEMENT, cleanAnnouncement),
                new SystemState(ANNOUNCEMENT_ENABLED, Boolean.toString(announcementEnabled)),
                new SystemState(MAP_EMBED_URL, cleanMap == null ? "" : cleanMap)
        ));
        return new SaveResult(true, null);
    }

    /**
     * Chấp nhận URL Google Maps Embed hoặc trích xuất thuộc tính src từ mã <iframe> của Google Maps.
     * Chỉ cho phép giao thức https và domain Google Maps để đảm bảo an toàn.
     */
    public static String normalizeGoogleMapEmbed(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String candidate = raw.strip();
        if (candidate.toLowerCase().contains("<iframe")) {
            Matcher m = IFRAME_SRC_PATTERN.matcher(candidate);
            if (!m.find()) {
                return null;
            }
            candidate = m.group(1).strip();
        }
        try {
            URI uri = URI.create(candidate);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                return null;
            }
            String host = uri.getHost();
            if (host == null) {
                return null;
            }
            String lowerHost = host.toLowerCase();
            if (!lowerHost.equals("www.google.com") && !lowerHost.equals("maps.google.com")
                    && !lowerHost.equals("google.com")) {
                return null;
            }
            String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase();
            String query = uri.getRawQuery() == null ? "" : uri.getRawQuery().toLowerCase();
            if (path.startsWith("/maps/embed")) {
                return candidate;
            }
            if (path.startsWith("/maps") && query.contains("output=embed")) {
                return candidate;
            }
            if (path.startsWith("/maps") && query.contains("q=")) {
                return candidate + (candidate.contains("?") ? "&output=embed" : "?output=embed");
            }
            return null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
