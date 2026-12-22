package com.sai.url_shortner_api.service;

import com.sai.url_shortner_api.dto.CreateUrlRequest;
import com.sai.url_shortner_api.entity.Url;
import com.sai.url_shortner_api.exception.UrlExpiredException;
import com.sai.url_shortner_api.exception.UrlNotFoundException;
import com.sai.url_shortner_api.repository.UrlRepository;
import com.sai.url_shortner_api.service.ShortCodeGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock
    private UrlRepository urlRepository;

        @Mock
        private ClickEventService clickEventService;

        @Mock
        private UrlCacheService urlCacheService;

    @Mock
    private ShortCodeGenerator shortCodeGenerator;

    private UrlService urlService;

        @BeforeEach
        void setUp() {
        MockitoAnnotations.openMocks(this);

        urlService = new UrlService(
                urlRepository,
                shortCodeGenerator,
                urlCacheService,
                clickEventService
        );
        }

    // 1. Create URL successfully
    @Test
    void createUrl_shouldCreateSuccessfully() {
        CreateUrlRequest request = new CreateUrlRequest();
        request.setOriginalUrl("https://example.com");

        when(shortCodeGenerator.generateShortCode()).thenReturn("abc123");

        when(urlRepository.saveAndFlush(any(Url.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Url result = urlService.createUrl(request);

        assertNotNull(result);
        assertEquals("abc123", result.getShortCode());
        assertEquals("https://example.com", result.getOriginalUrl());

        verify(urlRepository).saveAndFlush(any(Url.class));
    }

    // 2. Retry when short code collides
    @Test
    void createUrl_shouldRetryWhenShortCodeCollides() {
        CreateUrlRequest request = new CreateUrlRequest();
        request.setOriginalUrl("https://example.com");

        when(shortCodeGenerator.generateShortCode())
                .thenReturn("abc123", "xyz789");

        when(urlRepository.saveAndFlush(any(Url.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate key"))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(urlRepository.existsByShortCode("abc123"))
                .thenReturn(true);

        Url result = urlService.createUrl(request);

        assertNotNull(result);
        assertEquals("xyz789", result.getShortCode());

        verify(shortCodeGenerator, times(2)).generateShortCode();
        verify(urlRepository, times(2)).saveAndFlush(any(Url.class));
    }

    // 3. Stop after maximum retry attempts
    @Test
    void createUrl_shouldFailAfterMaximumAttempts() {
        CreateUrlRequest request = new CreateUrlRequest();
        request.setOriginalUrl("https://example.com");

        when(shortCodeGenerator.generateShortCode()).thenReturn("abc123");

        when(urlRepository.saveAndFlush(any(Url.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate key"));

        when(urlRepository.existsByShortCode("abc123"))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> urlService.createUrl(request)
        );

        verify(shortCodeGenerator, times(5)).generateShortCode();
        verify(urlRepository, times(5)).saveAndFlush(any(Url.class));
    }

    // 4. Redirect successfully and increment click count
    @Test
    void handleRedirect_shouldReturnOriginalUrlAndIncrementCount() {
        Url url = new Url("https://example.com", "abc123");

        when(urlRepository.findByShortCode("abc123"))
                .thenReturn(Optional.of(url));

        String result = urlService.handleRedirect("abc123");

        assertEquals("https://example.com", result);

        verify(urlRepository).incrementClickCount("abc123");
    }

    // 5. Reject expired URL without incrementing count
    @Test
    void handleRedirect_shouldThrowExceptionWhenUrlExpired() {
        Url url = new Url("https://example.com", "abc123");
        url.setExpirationDate(LocalDate.now().minusDays(1));

        when(urlRepository.findByShortCode("abc123"))
                .thenReturn(Optional.of(url));

        assertThrows(
                UrlExpiredException.class,
                () -> urlService.handleRedirect("abc123")
        );

        verify(urlRepository, never()).incrementClickCount("abc123");
    }

    // 6. Reject unknown short code
    @Test
    void handleRedirect_shouldThrowExceptionWhenUrlNotFound() {
        when(urlRepository.findByShortCode("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(
                UrlNotFoundException.class,
                () -> urlService.handleRedirect("unknown")
        );

        verify(urlRepository, never()).incrementClickCount("unknown");
    }
}