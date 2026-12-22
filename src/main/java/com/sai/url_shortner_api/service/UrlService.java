
package com.sai.url_shortner_api.service;

import com.sai.url_shortner_api.dto.CreateUrlRequest;
import com.sai.url_shortner_api.entity.Url;
import com.sai.url_shortner_api.exception.UrlExpiredException;
import com.sai.url_shortner_api.exception.UrlNotFoundException;
import com.sai.url_shortner_api.repository.UrlRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class UrlService {

    private final UrlRepository urlRepository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final UrlCacheService urlCacheService;
    private final ClickEventService clickEventService;

    public UrlService(
            UrlRepository urlRepository,
            ShortCodeGenerator shortCodeGenerator,
            UrlCacheService urlCacheService,
            ClickEventService clickEventService) {

        this.urlRepository = urlRepository;
        this.shortCodeGenerator = shortCodeGenerator;
        this.urlCacheService = urlCacheService;
        this.clickEventService = clickEventService;
    }

    public List<Url> getAllUrls() {
        return urlRepository.findAll();
    }

    public Url getUrlById(Long id) {
        return urlRepository.findById(id)
                .orElseThrow(() -> new UrlNotFoundException("URL Not Found"));
    }

    public Url getUrlByShortCode(String shortCode) {
        return urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException("URL Not Found"));
    }

    public Url createUrl(CreateUrlRequest request) {

        int maxAttempts = 5;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            String shortCode = shortCodeGenerator.generateShortCode();

            Url url = new Url(request.getOriginalUrl(), shortCode);
            url.setExpirationDate(request.getExpirationDate());

            try {
                Url savedUrl = urlRepository.saveAndFlush(url);

                urlCacheService.evict(shortCode);

                return savedUrl;

            } catch (DataIntegrityViolationException exception) {

                if (!urlRepository.existsByShortCode(shortCode)) {
                    throw exception;
                }
            }
        }

        throw new IllegalStateException(
                "Unable to generate a unique short code. Please try again."
        );
    }


    @Transactional
    public String handleRedirect(String shortCode) {

        if (urlCacheService.isNotFound(shortCode)) {
            throw new UrlNotFoundException("URL Not Found");
        }

        UrlCacheService.CachedUrl cached = urlCacheService.get(shortCode);

        if (cached != null) {
            urlRepository.incrementClickCount(shortCode);
            clickEventService.recordClick(cached.urlId(), shortCode);
            return cached.originalUrl();
        }

        Url url;

        try {
            url = getUrlByShortCode(shortCode);
        } catch (UrlNotFoundException exception) {
            urlCacheService.cacheNotFound(shortCode);
            throw exception;
        }

        if (url.getExpirationDate() != null
                && url.getExpirationDate().isBefore(LocalDate.now())) {
            throw new UrlExpiredException("URL Expired");
        }

        if (url.getExpirationDate() == null) {
            urlCacheService.cacheUrl(
                    shortCode,
                    url.getId(),
                    url.getOriginalUrl()
            );
        }

        urlRepository.incrementClickCount(shortCode);
        clickEventService.recordClick(url.getId(), shortCode);

        return url.getOriginalUrl();
    }

}
