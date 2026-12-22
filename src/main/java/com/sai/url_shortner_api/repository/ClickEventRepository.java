package com.sai.url_shortner_api.repository;

import com.sai.url_shortner_api.entity.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    @Query(value = """
            SELECT CAST(clicked_at AS DATE) AS click_date,
                   COUNT(*) AS total_clicks
            FROM click_events
            WHERE url_id = :urlId
              AND CAST(clicked_at AS DATE) BETWEEN :fromDate AND :toDate
            GROUP BY CAST(clicked_at AS DATE)
            ORDER BY click_date
            """, nativeQuery = true)
    List<Object[]> getDailyClicks(
            @Param("urlId") Long urlId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT COUNT(c)
            FROM ClickEvent c
            WHERE c.urlId = :urlId
            """)
    Long getTotalClicks(@Param("urlId") Long urlId);
}