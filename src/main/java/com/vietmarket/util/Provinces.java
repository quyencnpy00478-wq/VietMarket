package com.vietmarket.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vietmarket.exception.BusinessException;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

public final class Provinces {
    private static final Map<String, List<String>> WARDS = load();
    public static final List<String> ALL = List.copyOf(WARDS.keySet());

    private Provinces() {
    }

    public static void requireWard(String province, String ward) {
        if (province == null || ward == null || !WARDS.getOrDefault(province, List.of()).contains(ward)) {
            throw new BusinessException("Vui lòng chọn phường, xã hoặc đặc khu thuộc đúng tỉnh/thành phố.");
        }
    }

    private static Map<String, List<String>> load() {
        try (InputStream input = Provinces.class.getResourceAsStream("/static/data/wards.json")) {
            return new ObjectMapper().readValue(input, new TypeReference<>() {});
        } catch (IOException ex) {
            throw new IllegalStateException("Không đọc được danh mục địa chỉ VietMarket.", ex);
        }
    }
}
