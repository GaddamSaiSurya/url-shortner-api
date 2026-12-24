
package com.sai.url_shortner_api.controller;

import com.sai.url_shortner_api.dto.CreateUrlRequest;
import com.sai.url_shortner_api.dto.DailyClickAnalytics;
import com.sai.url_shortner_api.entity.Url;
import com.sai.url_shortner_api.exception.RateLimitExceededException;
import com.sai.url_shortner_api.service.ClickEventService;
import com.sai.url_shortner_api.service.RateLimiterService;
import com.sai.url_shortner_api.service.UrlService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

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

    @Operation(summary = "Get all URLs")
    @ApiResponse(responseCode = "200", description = "URLs retrieved successfully")
    @GetMapping("/urls")
    public List<Url> getAllUrls() {
        return urlService.getAllUrls();
    }

    @Operation(summary = "Get total clicks for a URL")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Total clicks retrieved"),
            @ApiResponse(responseCode = "404", description = "URL not found")
    })
    @GetMapping("/urls/{id}/analytics/total")
    public Long getTotalClicks(@PathVariable Long id) {
        return clickEventService.getTotalClicks(id);
    }

    @Operation(summary = "Get URL by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "URL found"),
            @ApiResponse(responseCode = "404", description = "URL not found")
    })
    @GetMapping("/urls/{id}")
    public Url getUrlById(@PathVariable Long id) {
        return urlService.getUrlById(id);
    }

    @Operation(summary = "Get URL by short code")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "URL found"),
            @ApiResponse(responseCode = "404", description = "Short code not found")
    })
    @GetMapping("/urls/code/{shortCode}")
    public Url getUrlByShortCode(@PathVariable String shortCode) {
        return urlService.getUrlByShortCode(shortCode);
    }

    @Operation(
            summary = "Create a shortened URL",
            description = "Creates a short URL. Limited to 10 requests per minute per client IP."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Short URL created",
                    content = @Content(
                            schema = @Schema(implementation = Url.class)
                    )
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Original URL and optional expiration date",
            required = true,
            content = @Content(
                    examples = @ExampleObject(
                            value = """
                                    {
                                      "originalUrl": "https://example.com",
                                      "expirationDate": "2027-12-31"
                                    }
                                    """
                    )
            )
    )
    @PostMapping("/urls")
    public ResponseEntity<Url> createUrl(
            @Valid @RequestBody CreateUrlRequest request,
            HttpServletRequest servletRequest
    ) {
        String clientIp = servletRequest.getRemoteAddr();

        if (!rateLimiterService.isAllowed(clientIp)) {
            throw new RateLimitExceededException(
                    "Rate limit exceeded. Try again later."
            );
        }

        Url createdUrl = urlService.createUrl(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(createdUrl);
    }

    @Operation(
            summary = "Redirect using short code",
            description = "Redirects to the original URL and records a click."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "302", description = "Redirect successful"),
            @ApiResponse(responseCode = "404", description = "Short code not found"),
            @ApiResponse(responseCode = "410", description = "URL expired")
    })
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

    @Operation(summary = "Get daily click analytics")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Analytics retrieved"),
            @ApiResponse(responseCode = "400", description = "Invalid date range"),
            @ApiResponse(responseCode = "404", description = "URL not found")
    })
    @GetMapping("/urls/{id}/analytics/daily")
    public List<DailyClickAnalytics> getDailyAnalytics(
            @PathVariable Long id,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to
    ) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "From date must be before or equal to to date"
            );
        }

        return clickEventService.getDailyAnalytics(id, from, to);
    }
}
