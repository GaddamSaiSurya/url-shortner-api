package com.sai.url_shortner_api.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "click_events",
    indexes = {
        @Index(name = "idx_click_url_id", columnList = "url_id"),
        @Index(name = "idx_click_timestamp", columnList = "clicked_at")
    }
)
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "url_id", nullable = false)
    private Long urlId;

    @Column(name = "short_code", nullable = false, length = 20)
    private String shortCode;

    @Column(name = "clicked_at", nullable = false)
    private LocalDateTime clickedAt;

    public ClickEvent() {
    }

    public ClickEvent(Long urlId, String shortCode) {
        this.urlId = urlId;
        this.shortCode = shortCode;
    }

    @PrePersist
    public void setClickedAt() {
        this.clickedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUrlId() {
        return urlId;
    }

    public String getShortCode() {
        return shortCode;
    }

    public LocalDateTime getClickedAt() {
        return clickedAt;
    }
}