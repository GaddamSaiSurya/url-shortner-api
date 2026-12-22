package com.sai.url_shortner_api.service;

import com.sai.url_shortner_api.entity.Url;
import com.sai.url_shortner_api.repository.UrlRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class UrlClickCountIntegrationTest {

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private UrlService urlService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void handleRedirect_shouldIncrementClickCountInDatabase() {

        // Arrange
        String shortCode = UUID.randomUUID()
                .toString()
                .substring(0, 6);

        Url url = new Url("https://example.com", shortCode);

        urlRepository.saveAndFlush(url);

        // Act
        String result = urlService.handleRedirect(shortCode);

        // Clear cached entity to read fresh database value
        entityManager.clear();

        Url updatedUrl = urlRepository.findByShortCode(shortCode)
                .orElseThrow();

        // Assert
        assertEquals("https://example.com", result);
        assertEquals(1, updatedUrl.getClickCount());
    }
}