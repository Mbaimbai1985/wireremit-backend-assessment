package com.wiremit.forexrateaggregator.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wiremit.forexrateaggregator.dto.ExternalApiRate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class ExternalForexApiService {
    private static final Logger logger = LoggerFactory.getLogger(ExternalForexApiService.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${app.forex.apis.exchangerate-api.url}")
    private String exchangeRateApiUrl;

    @Value("${app.forex.apis.exchangerate-api.enabled}")
    private boolean exchangeRateApiEnabled;

    @Value("${app.forex.apis.fixer.url}")
    private String fixerApiUrl;

    @Value("${app.forex.apis.fixer.api-key}")
    private String fixerApiKey;

    @Value("${app.forex.apis.fixer.enabled}")
    private boolean fixerApiEnabled;

    @Value("${app.forex.apis.currencyapi.url}")
    private String currencyApiUrl;

    @Value("${app.forex.apis.currencyapi.api-key}")
    private String currencyApiKey;

    @Value("${app.forex.apis.currencyapi.enabled}")
    private boolean currencyApiEnabled;

    public ExternalForexApiService() {
        this.webClient = WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public List<ExternalApiRate> fetchRatesFromAllAPIs(String baseCurrency, String targetCurrency) {
        String currencyPair = baseCurrency + "-" + targetCurrency;
        List<CompletableFuture<ExternalApiRate>> futures = new ArrayList<>();

        if (exchangeRateApiEnabled) {
            futures.add(fetchFromExchangeRateAPI(baseCurrency, targetCurrency, currencyPair).toFuture());
        }

        if (fixerApiEnabled && fixerApiKey != null && !fixerApiKey.isEmpty()) {
            futures.add(fetchFromFixerAPI(baseCurrency, targetCurrency, currencyPair).toFuture());
        }

        if (currencyApiEnabled && currencyApiKey != null && !currencyApiKey.isEmpty()) {
            futures.add(fetchFromCurrencyAPI(baseCurrency, targetCurrency, currencyPair).toFuture());
        }

        List<ExternalApiRate> results = new ArrayList<>();
        for (CompletableFuture<ExternalApiRate> future : futures) {
            try {
                ExternalApiRate rate = future.get();
                results.add(rate);
            } catch (Exception e) {
                logger.error("Error fetching rate for {}: {}", currencyPair, e.getMessage());
            }
        }

        return results;
    }

    private Mono<ExternalApiRate> fetchFromExchangeRateAPI(String baseCurrency, String targetCurrency, String currencyPair) {
        String url = exchangeRateApiUrl + "/" + baseCurrency;
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .map(response -> parseExchangeRateAPIResponse(response, targetCurrency, currencyPair))
                .onErrorReturn(new ExternalApiRate("ExchangeRate-API", currencyPair, "API call failed"));
    }

    private Mono<ExternalApiRate> fetchFromFixerAPI(String baseCurrency, String targetCurrency, String currencyPair) {
        String url = fixerApiUrl + "?access_key=" + fixerApiKey + "&base=" + baseCurrency + "&symbols=" + targetCurrency;
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .map(response -> parseFixerAPIResponse(response, targetCurrency, currencyPair))
                .onErrorReturn(new ExternalApiRate("Fixer.io", currencyPair, "API call failed"));
    }

    private Mono<ExternalApiRate> fetchFromCurrencyAPI(String baseCurrency, String targetCurrency, String currencyPair) {
        String url = currencyApiUrl + "?apikey=" + currencyApiKey + "&base_currency=" + baseCurrency + "&currencies=" + targetCurrency;
        
        return webClient.get()
                .uri(url)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .map(response -> parseCurrencyAPIResponse(response, targetCurrency, currencyPair))
                .onErrorReturn(new ExternalApiRate("CurrencyAPI", currencyPair, "API call failed"));
    }

    private ExternalApiRate parseExchangeRateAPIResponse(String response, String targetCurrency, String currencyPair) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode rates = root.get("rates");
            
            if (rates != null && rates.has(targetCurrency)) {
                BigDecimal rate = rates.get(targetCurrency).decimalValue();
                return new ExternalApiRate("ExchangeRate-API", currencyPair, rate);
            }
            
            return new ExternalApiRate("ExchangeRate-API", currencyPair, "Rate not found in response");
        } catch (Exception e) {
            logger.error("Error parsing ExchangeRate-API response: {}", e.getMessage());
            return new ExternalApiRate("ExchangeRate-API", currencyPair, "Failed to parse response");
        }
    }

    private ExternalApiRate parseFixerAPIResponse(String response, String targetCurrency, String currencyPair) {
        try {
            JsonNode root = objectMapper.readTree(response);
            
            if (root.get("success").asBoolean()) {
                JsonNode rates = root.get("rates");
                if (rates != null && rates.has(targetCurrency)) {
                    BigDecimal rate = rates.get(targetCurrency).decimalValue();
                    return new ExternalApiRate("Fixer.io", currencyPair, rate);
                }
            }
            
            String error = root.has("error") ? root.get("error").get("info").asText() : "Unknown error";
            return new ExternalApiRate("Fixer.io", currencyPair, error);
        } catch (Exception e) {
            logger.error("Error parsing Fixer.io response: {}", e.getMessage());
            return new ExternalApiRate("Fixer.io", currencyPair, "Failed to parse response");
        }
    }

    private ExternalApiRate parseCurrencyAPIResponse(String response, String targetCurrency, String currencyPair) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.get("data");
            
            if (data != null && data.has(targetCurrency)) {
                BigDecimal rate = data.get(targetCurrency).get("value").decimalValue();
                return new ExternalApiRate("CurrencyAPI", currencyPair, rate);
            }
            
            return new ExternalApiRate("CurrencyAPI", currencyPair, "Rate not found in response");
        } catch (Exception e) {
            logger.error("Error parsing CurrencyAPI response: {}", e.getMessage());
            return new ExternalApiRate("CurrencyAPI", currencyPair, "Failed to parse response");
        }
    }
}