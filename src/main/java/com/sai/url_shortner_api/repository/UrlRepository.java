package com.sai.url_shortner_api.repository;

import com.sai.url_shortner_api.entity.Url;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UrlRepository extends JpaRepository<Url, Long> {

    Optional<Url> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    @Modifying
    @Query("""
        UPDATE Url u
        SET u.clickCount = u.clickCount + 1
        WHERE u.shortCode = :shortCode
        """)
    int incrementClickCount(@Param("shortCode") String shortCode);
}