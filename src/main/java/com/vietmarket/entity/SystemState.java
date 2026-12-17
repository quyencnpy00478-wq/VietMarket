package com.vietmarket.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_states")
public class SystemState {

    public static final String KEY_FIRST_ADMIN_ASSIGNED = "FIRST_ADMIN_ASSIGNED";

    @Id
    @Column(name = "state_key", length = 64, nullable = false)
    private String stateKey;

    @Column(name = "state_value", length = 2000, nullable = false)
    private String stateValue;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public SystemState() {
    }

    public SystemState(String stateKey, String stateValue) {
        this.stateKey = stateKey;
        this.stateValue = stateValue;
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public String getStateKey() {
        return stateKey;
    }

    public void setStateKey(String stateKey) {
        this.stateKey = stateKey;
    }

    public String getStateValue() {
        return stateValue;
    }

    public void setStateValue(String stateValue) {
        this.stateValue = stateValue;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

