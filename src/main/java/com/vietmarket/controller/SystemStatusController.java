package com.vietmarket.controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
@RestController
public class SystemStatusController {
    @GetMapping("/system/status")
    public Map<String, String> status() { return Map.of("application", "VietMarket", "status", "UP"); }
}
