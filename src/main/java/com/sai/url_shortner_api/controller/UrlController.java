
package com.sai.url_shortner_api.controller;

import com.sai.url_shortner_api.dto.CreateUrlRequest;
import com.sai.url_shortner_api.entity.Url;
import com.sai.url_shortner_api.exception.RateLimitExceededException;
import com.sai.url_shortner_api.service.RateLimiterService;
import com.sai.url_shortner_api.service.UrlService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import com.sai.url_shortner_api.dto.DailyClickAnalytics;
import com.sai.url_shortner_api.service.ClickEventService;
import java.time.LocalDate;

@RestController
public class UrlController {

    private final UrlService urlService;
    private final RateLimiterService rateLimiterService;
    private final ClickEventService clickEventService;

    public UrlController(
            UrlService urlService,
            RateLimiterService rateLimiterService,
            ClickEventService clickEventService
    ) {
        this.urlService = urlService;
        this.rateLimiterService = rateLimiterService;
        this.clickEventService = clickEventService;
    }

    @GetMapping("/urls")
    public List<Url> getAllUrls() {
        return urlService.getAllUrls();
    }

    @GetMapping("/urls/{id}/analytics/total")
    public Long getTotalClicks(@PathVariable Long id) {
        return clickEventService.getTotalClicks(id);
    }

    @GetMapping("/urls/{id}")
    public Url getUrlById(@PathVariable Long id) {
        return urlService.getUrlById(id);
    }

    @GetMapping("/urls/code/{shortCode}")
    public Url getUrlByShortCode(@PathVariable String shortCode) {
        return urlService.getUrlByShortCode(shortCode);
    }

    @PostMapping("/urls")
    public ResponseEntity<Url> createUrl(
            @Valid @RequestBody CreateUrlRequest request,
            @RequestHeader(value = "X-Forwarded-For", required = false)
            String forwardedFor,
            jakarta.servlet.http.HttpServletRequest servletRequest
    ) {
        String clientIp = forwardedFor != null
                ? forwardedFor.split(",")[0].trim()
                : servletRequest.getRemoteAddr();

        if (!rateLimiterService.isAllowed(clientIp)) {
            throw new RateLimitExceededException(
                    "Rate limit exceeded. Try again later."
            );
        }

        Url createdUrl = urlService.createUrl(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(createdUrl);
    }

    @GetMapping("/{shortCode}")
    public ResponseEntity<Void> redirect(
            @PathVariable String shortCode
    ) {
        String originalUrl = urlService.handleRedirect(shortCode);

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(URI.create(originalUrl))
                .build();
    }

    @GetMapping("/urls/{id}/analytics/daily")
    public List<DailyClickAnalytics> getDailyAnalytics(
            @PathVariable Long id,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to) {

        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "From date must be before or equal to to date"
            );
        }

        return clickEventService.getDailyAnalytics(id, from, to);
    }
}
