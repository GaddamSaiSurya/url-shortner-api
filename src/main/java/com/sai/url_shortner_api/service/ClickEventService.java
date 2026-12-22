package com.sai.url_shortner_api.service;

import com.sai.url_shortner_api.dto.DailyClickAnalytics;
import com.sai.url_shortner_api.entity.ClickEvent;
import com.sai.url_shortner_api.repository.ClickEventRepository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClickEventService {

    private final ClickEventRepository clickEventRepository;

    public ClickEventService(ClickEventRepository clickEventRepository) {
        this.clickEventRepository = clickEventRepository;
    }

    @Async
    @Transactional
    public void recordClick(Long urlId, String shortCode) {
        clickEventRepository.save(new ClickEvent(urlId, shortCode));
    }

    public List<DailyClickAnalytics> getDailyAnalytics(
            Long urlId,
            LocalDate fromDate,
            LocalDate toDate) {

        return clickEventRepository.getDailyClicks(urlId, fromDate, toDate)
                .stream()
                .map(row -> new DailyClickAnalytics(
                        ((java.sql.Date) row[0]).toLocalDate(),
                        ((Number) row[1]).longValue()
                ))
                .toList();
    }

    public Long getTotalClicks(Long urlId) {
        return clickEventRepository.getTotalClicks(urlId);
    }
}