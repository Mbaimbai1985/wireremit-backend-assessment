package com.wiremit.forexrateaggregator.service;

import com.wiremit.forexrateaggregator.dto.ExternalApiRate;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExternalForexApiServiceTest {

    private ExternalForexApiService externalForexApiService;
    private MockWebServer mockWebServer;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        
        externalForexApiService = new ExternalForexApiService();
        
        String baseUrl = mockWebServer.url("/").toString();
        ReflectionTestUtils.setField(externalForexApiService, "exchangeRateApiUrl", baseUrl + "exchangerate");
        ReflectionTestUtils.setField(externalForexApiService, "exchangeRateApiEnabled", true);
        ReflectionTestUtils.setField(externalForexApiService, "fixerApiUrl", baseUrl + "fixer");
        ReflectionTestUtils.setField(externalForexApiService, "fixerApiKey", "test-key");
        ReflectionTestUtils.setField(externalForexApiService, "fixerApiEnabled", false);
        ReflectionTestUtils.setField(externalForexApiService, "currencyApiUrl", baseUrl + "currency");
        ReflectionTestUtils.setField(externalForexApiService, "currencyApiKey", "test-key");
        ReflectionTestUtils.setField(externalForexApiService, "currencyApiEnabled", false);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    void fetchRatesFromAllAPIs_SuccessfulResponse() {
        String exchangeRateResponse = """
            {
                "rates": {
                    "GBP": 0.8
                }
            }
            """;
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(exchangeRateResponse)
                .addHeader("Content-Type", "application/json"));
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertEquals(1, rates.size());
        
        ExternalApiRate rate = rates.get(0);
        assertEquals("ExchangeRate-API", rate.getSource());
        assertEquals("USD-GBP", rate.getCurrencyPair());
        assertEquals(new BigDecimal("0.8"), rate.getRate());
        assertTrue(rate.isSuccess());
    }

    @Test
    void fetchRatesFromAllAPIs_ApiError() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("Internal Server Error"));
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertEquals(1, rates.size());
        ExternalApiRate rate = rates.get(0);
        assertEquals("ExchangeRate-API", rate.getSource());
        assertEquals("USD-GBP", rate.getCurrencyPair());
        assertFalse(rate.isSuccess());
        assertEquals("API call failed", rate.getErrorMessage());
    }

    @Test
    void fetchRatesFromAllAPIs_InvalidJsonResponse() {
        String invalidJson = "{ invalid json }";
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(invalidJson)
                .addHeader("Content-Type", "application/json"));
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertEquals(1, rates.size());
        
        ExternalApiRate rate = rates.get(0);
        assertEquals("ExchangeRate-API", rate.getSource());
        assertFalse(rate.isSuccess());
        assertEquals("Failed to parse response", rate.getErrorMessage());
    }

    @Test
    void fetchRatesFromAllAPIs_MissingCurrencyInResponse() {
        String exchangeRateResponse = """
            {
                "rates": {
                    "EUR": 0.9
                }
            }
            """;
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(exchangeRateResponse)
                .addHeader("Content-Type", "application/json"));
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertEquals(1, rates.size());
        
        ExternalApiRate rate = rates.get(0);
        assertEquals("ExchangeRate-API", rate.getSource());
        assertFalse(rate.isSuccess());
        assertEquals("Rate not found in response", rate.getErrorMessage());
    }

    @Test
    void fetchRatesFromAllAPIs_WithFixerApiEnabled() {
        ReflectionTestUtils.setField(externalForexApiService, "fixerApiEnabled", true);
        
        String exchangeRateResponse = """
            {
                "rates": {
                    "GBP": 0.8
                }
            }
            """;
            
        String fixerResponse = """
            {
                "success": true,
                "rates": {
                    "GBP": 0.85
                }
            }
            """;
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(exchangeRateResponse)
                .addHeader("Content-Type", "application/json"));
                
        mockWebServer.enqueue(new MockResponse()
                .setBody(fixerResponse)
                .addHeader("Content-Type", "application/json"));
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertEquals(2, rates.size());
        assertTrue(rates.stream().anyMatch(r -> "ExchangeRate-API".equals(r.getSource())));
        assertTrue(rates.stream().anyMatch(r -> "Fixer.io".equals(r.getSource())));
    }

    @Test
    void fetchRatesFromAllAPIs_FixerApiError() {
        ReflectionTestUtils.setField(externalForexApiService, "fixerApiEnabled", true);
        
        String exchangeRateResponse = """
            {
                "rates": {
                    "GBP": 0.8
                }
            }
            """;
            
        String fixerErrorResponse = """
            {
                "success": false,
                "error": {
                    "info": "Invalid API key"
                }
            }
            """;
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(exchangeRateResponse)
                .addHeader("Content-Type", "application/json"));
                
        mockWebServer.enqueue(new MockResponse()
                .setBody(fixerErrorResponse)
                .addHeader("Content-Type", "application/json"));
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertEquals(2, rates.size());
        
        ExternalApiRate fixerRate = rates.stream()
                .filter(r -> "Fixer.io".equals(r.getSource()))
                .findFirst()
                .orElse(null);
                
        assertNotNull(fixerRate);
        assertFalse(fixerRate.isSuccess());
        assertEquals("Invalid API key", fixerRate.getErrorMessage());
    }

    @Test
    void fetchRatesFromAllAPIs_NoEnabledApis() {
        ReflectionTestUtils.setField(externalForexApiService, "exchangeRateApiEnabled", false);
        ReflectionTestUtils.setField(externalForexApiService, "fixerApiEnabled", false);
        ReflectionTestUtils.setField(externalForexApiService, "currencyApiEnabled", false);
        List<ExternalApiRate> rates = externalForexApiService.fetchRatesFromAllAPIs("USD", "GBP");
        assertNotNull(rates);
        assertTrue(rates.isEmpty());
    }
}