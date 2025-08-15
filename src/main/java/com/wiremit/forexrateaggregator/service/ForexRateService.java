package com.wiremit.forexrateaggregator.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wiremit.forexrateaggregator.dto.ExternalApiRate;
import com.wiremit.forexrateaggregator.dto.ForexRateResponse;
import com.wiremit.forexrateaggregator.entity.ForexRate;
import com.wiremit.forexrateaggregator.repository.ForexRateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ForexRateService {
    private static final Logger logger = LoggerFactory.getLogger(ForexRateService.class);

    @Autowired
    private ExternalForexApiService externalApiService;

    @Autowired
    private ForexRateRepository forexRateRepository;

    @Value("${app.forex.markup}")
    private BigDecimal markupPercent;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final List<String[]> CURRENCY_PAIRS = Arrays.asList(
            new String[]{"USD", "GBP"},
            new String[]{"USD", "ZAR"},
            new String[]{"ZAR", "GBP"}
    );

    public List<ForexRateResponse> getAllLatestRates() {
        List<ForexRateResponse> results = new ArrayList<>();
        
        for (String[] pair : CURRENCY_PAIRS) {
            String currencyPair = pair[0] + "-" + pair[1];
            Optional<ForexRate> latestRate = forexRateRepository.findLatestByCurrencyPair(currencyPair);
            
            if (latestRate.isPresent()) {
                ForexRate rate = latestRate.get();
                results.add(new ForexRateResponse(
                        rate.getCurrencyPair(),
                        rate.getRate(),
                        rate.getAverageRate(),
                        rate.getMarkupRate(),
                        rate.getTimestamp()
                ));
            } else {
                ForexRateResponse freshRate = fetchAndCalculateRate(pair[0], pair[1]);
                if (freshRate != null) {
                    results.add(freshRate);
                }
            }
        }
        
        return results;
    }

    public ForexRateResponse getLatestRateForCurrency(String currency) {
        for (String[] pair : CURRENCY_PAIRS) {
            if (pair[0].equalsIgnoreCase(currency) || pair[1].equalsIgnoreCase(currency)) {
                String currencyPair = pair[0] + "-" + pair[1];
                Optional<ForexRate> latestRate = forexRateRepository.findLatestByCurrencyPair(currencyPair);
                if (latestRate.isPresent()) {
                    ForexRate rate = latestRate.get();
                    return new ForexRateResponse(
                            rate.getCurrencyPair(),
                            rate.getRate(),
                            rate.getAverageRate(),
                            rate.getMarkupRate(),
                            rate.getTimestamp()
                    );
                } else {
                    return fetchAndCalculateRate(pair[0], pair[1]);
                }
            }
        }
        
        return null;
    }

    public List<ForexRateResponse> getHistoricalRates(int hours) {
        LocalDateTime fromDate = LocalDateTime.now().minusHours(hours);
        List<ForexRate> historicalRates = forexRateRepository.findByTimestampAfter(fromDate);
        
        return historicalRates.stream()
                .map(rate -> new ForexRateResponse(
                        rate.getCurrencyPair(),
                        rate.getRate(),
                        rate.getAverageRate(),
                        rate.getMarkupRate(),
                        rate.getTimestamp()
                ))
                .collect(Collectors.toList());
    }

    public List<ForexRateResponse> getHistoricalRatesForCurrency(String currency, int hours) {
        List<String> matchingPairs = CURRENCY_PAIRS.stream()
                .filter(pair -> pair[0].equalsIgnoreCase(currency) || pair[1].equalsIgnoreCase(currency))
                .map(pair -> pair[0] + "-" + pair[1])
                .collect(Collectors.toList());

        if (matchingPairs.isEmpty()) {
            return new ArrayList<>();
        }

        LocalDateTime fromDate = LocalDateTime.now().minusHours(hours);
        List<ForexRate> historicalRates = new ArrayList<>();
        
        for (String currencyPair : matchingPairs) {
            historicalRates.addAll(
                forexRateRepository.findByCurrencyPairAndTimestampAfter(currencyPair, fromDate)
            );
        }
        
        return historicalRates.stream()
                .map(rate -> new ForexRateResponse(
                        rate.getCurrencyPair(),
                        rate.getRate(),
                        rate.getAverageRate(),
                        rate.getMarkupRate(),
                        rate.getTimestamp()
                ))
                .sorted((r1, r2) -> r2.getTimestamp().compareTo(r1.getTimestamp()))
                .collect(Collectors.toList());
    }

    @Scheduled(fixedRateString = "${app.forex.refresh-interval}")
    public void refreshAllRates() {
        logger.info("Starting scheduled refresh of forex rates");
        
        for (String[] pair : CURRENCY_PAIRS) {
            try {
                fetchAndCalculateRate(pair[0], pair[1]);
                logger.info("Successfully refreshed rate for {}-{}", pair[0], pair[1]);
            } catch (Exception e) {
                logger.error("Failed to refresh rate for {}-{}: {}", pair[0], pair[1], e.getMessage());
            }
        }
        
        logger.info("Completed scheduled refresh of forex rates");
    }

    private ForexRateResponse fetchAndCalculateRate(String baseCurrency, String targetCurrency) {
        logger.info("Fetching rates for {}-{}", baseCurrency, targetCurrency);
        
        List<ExternalApiRate> apiRates = externalApiService.fetchRatesFromAllAPIs(baseCurrency, targetCurrency);
        
        if (apiRates.isEmpty()) {
            logger.warn("No API rates received for {}-{}", baseCurrency, targetCurrency);
            return null;
        }

        List<BigDecimal> successfulRates = apiRates.stream()
                .filter(ExternalApiRate::isSuccess)
                .map(ExternalApiRate::getRate)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (successfulRates.isEmpty()) {
            logger.warn("No successful rates received for {}-{}", baseCurrency, targetCurrency);
            return null;
        }
        BigDecimal averageRate = calculateAverage(successfulRates);
        BigDecimal markupRate = applyMarkup(averageRate);
        String currencyPair = baseCurrency + "-" + targetCurrency;
        String sourceRatesJson = convertApiRatesToJson(apiRates);
        ForexRate forexRate = new ForexRate(currencyPair, markupRate, averageRate, markupRate, sourceRatesJson);
        forexRateRepository.save(forexRate);
        
        logger.info("Saved new rate for {}: average={}, markup={}", currencyPair, averageRate, markupRate);
        
        return new ForexRateResponse(currencyPair, markupRate, averageRate, markupRate, forexRate.getTimestamp());
    }

    private BigDecimal calculateAverage(List<BigDecimal> rates) {
        if (rates.isEmpty()) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal sum = rates.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        return sum.divide(BigDecimal.valueOf(rates.size()), 6, RoundingMode.HALF_UP);
    }

    private BigDecimal applyMarkup(BigDecimal rate) {
        BigDecimal markup = rate.multiply(markupPercent);
        return rate.add(markup).setScale(6, RoundingMode.HALF_UP);
    }

    private String convertApiRatesToJson(List<ExternalApiRate> apiRates) {
        try {
            Map<String, Object> ratesMap = new HashMap<>();
            for (ExternalApiRate apiRate : apiRates) {
                Map<String, Object> rateData = new HashMap<>();
                rateData.put("rate", apiRate.getRate());
                rateData.put("success", apiRate.isSuccess());
                rateData.put("timestamp", apiRate.getTimestamp().toString());
                if (!apiRate.isSuccess()) {
                    rateData.put("error", apiRate.getErrorMessage());
                }
                ratesMap.put(apiRate.getSource(), rateData);
            }
            return objectMapper.writeValueAsString(ratesMap);
        } catch (JsonProcessingException e) {
            logger.error("Error converting API rates to JSON: {}", e.getMessage());
            return "{}";
        }
    }
}