package com.sai.url_shortner_api.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public class CreateUrlRequest {

    @NotBlank(message="Original URL cannot be blank")
    private String originalUrl;

    private LocalDate expirationDate;

    public CreateUrlRequest() {
    }

    public String getOriginalUrl() {
        return originalUrl;
    }


    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDate expirationDate) {
        this.expirationDate = expirationDate;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }
}
