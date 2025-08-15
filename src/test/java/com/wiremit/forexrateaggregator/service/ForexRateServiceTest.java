package com.wiremit.forexrateaggregator.service;

import com.wiremit.forexrateaggregator.TestDataFactory;
import com.wiremit.forexrateaggregator.dto.ExternalApiRate;
import com.wiremit.forexrateaggregator.dto.ForexRateResponse;
import com.wiremit.forexrateaggregator.entity.ForexRate;
import com.wiremit.forexrateaggregator.repository.ForexRateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ForexRateServiceTest {

    @Mock
    private ExternalForexApiService externalApiService;

    @Mock
    private ForexRateRepository forexRateRepository;

    @InjectMocks
    private ForexRateService forexRateService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(forexRateService, "markupPercent", new BigDecimal("0.10"));
    }

    @Test
    void getAllLatestRates_WithCachedRates() {
        ForexRate usdGbpRate = TestDataFactory.createTestForexRate("USD-GBP");
        ForexRate usdZarRate = TestDataFactory.createTestForexRate("USD-ZAR");
        ForexRate zarGbpRate = TestDataFactory.createTestForexRate("ZAR-GBP");

        when(forexRateRepository.findLatestByCurrencyPair("USD-GBP")).thenReturn(Optional.of(usdGbpRate));
        when(forexRateRepository.findLatestByCurrencyPair("USD-ZAR")).thenReturn(Optional.of(usdZarRate));
        when(forexRateRepository.findLatestByCurrencyPair("ZAR-GBP")).thenReturn(Optional.of(zarGbpRate));
        List<ForexRateResponse> results = forexRateService.getAllLatestRates();
        assertNotNull(results);
        assertEquals(3, results.size());
        
        verify(forexRateRepository).findLatestByCurrencyPair("USD-GBP");
        verify(forexRateRepository).findLatestByCurrencyPair("USD-ZAR");
        verify(forexRateRepository).findLatestByCurrencyPair("ZAR-GBP");
        verifyNoInteractions(externalApiService);
    }

    @Test
    void getAllLatestRates_WithMissingRates() {

        ForexRate usdGbpRate = TestDataFactory.createTestForexRate("USD-GBP");
        ExternalApiRate apiRate = TestDataFactory.createSuccessfulApiRate("ExchangeRate-API", "USD-ZAR");

        when(forexRateRepository.findLatestByCurrencyPair("USD-GBP")).thenReturn(Optional.of(usdGbpRate));
        when(forexRateRepository.findLatestByCurrencyPair("USD-ZAR")).thenReturn(Optional.empty());
        when(forexRateRepository.findLatestByCurrencyPair("ZAR-GBP")).thenReturn(Optional.empty());
        
        when(externalApiService.fetchRatesFromAllAPIs("USD", "ZAR")).thenReturn(Arrays.asList(apiRate));
        when(externalApiService.fetchRatesFromAllAPIs("ZAR", "GBP")).thenReturn(Arrays.asList(apiRate));
        when(forexRateRepository.save(any(ForexRate.class))).thenReturn(new ForexRate());
        List<ForexRateResponse> results = forexRateService.getAllLatestRates();
        assertNotNull(results);
        assertEquals(3, results.size());
        
        verify(externalApiService).fetchRatesFromAllAPIs("USD", "ZAR");
        verify(externalApiService).fetchRatesFromAllAPIs("ZAR", "GBP");
        verify(forexRateRepository, times(2)).save(any(ForexRate.class));
    }

    @Test
    void getLatestRateForCurrency_Found() {
        ForexRate usdGbpRate = TestDataFactory.createTestForexRate("USD-GBP");
        when(forexRateRepository.findLatestByCurrencyPair("USD-GBP")).thenReturn(Optional.of(usdGbpRate));
        ForexRateResponse result = forexRateService.getLatestRateForCurrency("USD");
        assertNotNull(result);
        assertEquals("USD-GBP", result.getCurrencyPair());
        assertEquals(usdGbpRate.getRate(), result.getRate());
    }

    @Test
    void getLatestRateForCurrency_NotFound() {
        ForexRateResponse result = forexRateService.getLatestRateForCurrency("EUR");
        assertNull(result);
    }

    @Test
    void getHistoricalRates_Success() {
        LocalDateTime fromDate = LocalDateTime.now().minusHours(24);
        List<ForexRate> historicalRates = Arrays.asList(
                TestDataFactory.createTestForexRate("USD-GBP"),
                TestDataFactory.createTestForexRate("USD-ZAR")
        );
        
        when(forexRateRepository.findByTimestampAfter(any(LocalDateTime.class))).thenReturn(historicalRates);
        List<ForexRateResponse> results = forexRateService.getHistoricalRates(24);
        assertNotNull(results);
        assertEquals(2, results.size());
        verify(forexRateRepository).findByTimestampAfter(any(LocalDateTime.class));
    }

    @Test
    void getHistoricalRatesForCurrency_Success() {
        List<ForexRate> historicalRates = Arrays.asList(TestDataFactory.createTestForexRate("USD-GBP"));
        when(forexRateRepository.findByCurrencyPairAndTimestampAfter(eq("USD-GBP"), any(LocalDateTime.class)))
                .thenReturn(historicalRates);
        List<ForexRateResponse> results = forexRateService.getHistoricalRatesForCurrency("USD", 24);
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("USD-GBP", results.get(0).getCurrencyPair());
    }

    @Test
    void getHistoricalRatesForCurrency_UnsupportedCurrency() {
        List<ForexRateResponse> results = forexRateService.getHistoricalRatesForCurrency("EUR", 24);
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void refreshAllRates_Success() {
        ExternalApiRate apiRate = TestDataFactory.createSuccessfulApiRate("ExchangeRate-API", "USD-GBP");
        when(externalApiService.fetchRatesFromAllAPIs(anyString(), anyString()))
                .thenReturn(Arrays.asList(apiRate));
        when(forexRateRepository.save(any(ForexRate.class))).thenReturn(new ForexRate());
        forexRateService.refreshAllRates();
        verify(externalApiService, times(3)).fetchRatesFromAllAPIs(anyString(), anyString());
        verify(forexRateRepository, times(3)).save(any(ForexRate.class));
    }

    @Test
    void refreshAllRates_WithApiFailure() {
        when(externalApiService.fetchRatesFromAllAPIs(anyString(), anyString()))
                .thenThrow(new RuntimeException("API failure"));
        forexRateService.refreshAllRates();
        verify(externalApiService, times(3)).fetchRatesFromAllAPIs(anyString(), anyString());
        verifyNoInteractions(forexRateRepository);
    }

    @Test
    void fetchAndCalculateRate_Success() {
        ExternalApiRate apiRate1 = TestDataFactory.createSuccessfulApiRate("API1", "USD-GBP");
        apiRate1.setRate(new BigDecimal("1.20"));
        
        ExternalApiRate apiRate2 = TestDataFactory.createSuccessfulApiRate("API2", "USD-GBP");
        apiRate2.setRate(new BigDecimal("1.30"));
        
        when(externalApiService.fetchRatesFromAllAPIs("USD", "GBP"))
                .thenReturn(Arrays.asList(apiRate1, apiRate2));
        when(forexRateRepository.save(any(ForexRate.class))).thenReturn(new ForexRate());
        forexRateService.refreshAllRates();
        ArgumentCaptor<ForexRate> rateCaptor = ArgumentCaptor.forClass(ForexRate.class);
        verify(forexRateRepository, atLeastOnce()).save(rateCaptor.capture());
        
        ForexRate savedRate = rateCaptor.getValue();
        assertNotNull(savedRate);
        assertEquals("USD-GBP", savedRate.getCurrencyPair());
        assertEquals(new BigDecimal("1.375000"), savedRate.getMarkupRate());
    }

    @Test
    void fetchAndCalculateRate_NoSuccessfulRates() {

        ExternalApiRate failedApiRate = TestDataFactory.createFailedApiRate("API1", "USD-GBP");
        when(externalApiService.fetchRatesFromAllAPIs("USD", "GBP"))
                .thenReturn(Arrays.asList(failedApiRate));
        forexRateService.refreshAllRates();
        verify(externalApiService).fetchRatesFromAllAPIs("USD", "GBP");
        verifyNoMoreInteractions(forexRateRepository);
    }

    @Test
    void fetchAndCalculateRate_EmptyApiResponse() {
        when(externalApiService.fetchRatesFromAllAPIs("USD", "GBP"))
                .thenReturn(Collections.emptyList());
        forexRateService.refreshAllRates();
        verify(externalApiService).fetchRatesFromAllAPIs("USD", "GBP");
        verifyNoMoreInteractions(forexRateRepository);
    }
}