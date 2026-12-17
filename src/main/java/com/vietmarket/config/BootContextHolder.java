package com.vietmarket.config;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Holds a fresh unique ID for each JVM boot so any stale session/cart surviving
 * across local restarts is invalidated immediately.
 */
@Component
public class BootContextHolder implements HttpSessionListener {

    public static final String SESSION_KEY = "VIETMARKET_SERVER_BOOT_ID";
    public static final String BOOT_ID = UUID.randomUUID().toString();

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        se.getSession().setAttribute(SESSION_KEY, BOOT_ID);
    }
}

