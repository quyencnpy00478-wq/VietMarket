package com.vietmarket.repository;

import com.vietmarket.entity.SystemState;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SystemStateRepository extends JpaRepository<SystemState, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SystemState s WHERE s.stateKey = :key")
    Optional<SystemState> findByStateKeyForUpdate(@Param("key") String key);
}

