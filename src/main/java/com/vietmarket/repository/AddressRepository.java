package com.vietmarket.repository;

import com.vietmarket.entity.Address;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByUserIdOrderByDefaultAddressDescIdDesc(Long userId);

    Optional<Address> findFirstByUserIdAndDefaultAddressTrue(Long userId);

    long countByUserId(Long userId);

    @Query("""
            SELECT a FROM Address a
            WHERE (:kw IS NULL OR :kw = ''
                   OR LOWER(a.user.email) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(a.fullName) LIKE LOWER(CONCAT('%', :kw, '%'))
                   OR LOWER(a.province) LIKE LOWER(CONCAT('%', :kw, '%')))
            ORDER BY a.createdAt DESC
            """)
    Page<Address> adminSearch(@Param("kw") String kw, Pageable pageable);
}
