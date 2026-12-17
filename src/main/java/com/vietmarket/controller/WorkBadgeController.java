package com.vietmarket.controller;

import com.vietmarket.service.WorkBadges;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class WorkBadgeController {
    private final WorkBadges workBadges;

    @GetMapping("/work-counts")
    public ResponseEntity<Map<String, Long>> counts() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(workBadges.counts());
    }
}

