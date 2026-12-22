package com.sai.url_shortner_api.dto;

import java.time.LocalDate;

public record DailyClickAnalytics(
        LocalDate date,
        Long totalClicks
) {}