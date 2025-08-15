package com.wiremit.forexrateaggregator.controller;

import com.wiremit.forexrateaggregator.dto.ApiResponse;
import com.wiremit.forexrateaggregator.dto.ForexRateResponse;
import com.wiremit.forexrateaggregator.service.ForexRateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ForexRateController {
    private static final Logger logger = LoggerFactory.getLogger(ForexRateController.class);

    @Autowired
    private ForexRateService forexRateService;

    @GetMapping("/rates")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ForexRateResponse>>> getAllRates() {
        try {
            List<ForexRateResponse> rates = forexRateService.getAllLatestRates();
            
            if (rates.isEmpty()) {
                return ResponseEntity.ok(ApiResponse.success("No rates available at the moment", rates));
            }
            
            return ResponseEntity.ok(ApiResponse.success("Latest forex rates retrieved successfully", rates));
        } catch (Exception e) {
            logger.error("Error retrieving forex rates: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to retrieve forex rates: " + e.getMessage()));
        }
    }

    @GetMapping("/rates/{currency}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ForexRateResponse>> getRateForCurrency(@PathVariable String currency) {
        try {
            String currencyUpper = currency.toUpperCase();
            ForexRateResponse rate = forexRateService.getLatestRateForCurrency(currencyUpper);
            
            if (rate == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Currency '" + currencyUpper + "' not supported. Supported currencies: USD, GBP, ZAR"));
            }
            
            return ResponseEntity.ok(ApiResponse.success("Rate for " + currencyUpper + " retrieved successfully", rate));
        } catch (Exception e) {
            logger.error("Error retrieving rate for currency {}: {}", currency, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to retrieve rate for currency: " + e.getMessage()));
        }
    }

    @GetMapping("/historical/rates")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ForexRateResponse>>> getHistoricalRates(
            @RequestParam(defaultValue = "24") int hours) {
        try {
            if (hours <= 0 || hours > 168) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(ApiResponse.error("Hours parameter must be between 1 and 168 (1 week)"));
            }
            
            List<ForexRateResponse> rates = forexRateService.getHistoricalRates(hours);
            
            String message = String.format("Historical rates for the last %d hours retrieved successfully", hours);
            return ResponseEntity.ok(ApiResponse.success(message, rates));
        } catch (Exception e) {
            logger.error("Error retrieving historical rates: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to retrieve historical rates: " + e.getMessage()));
        }
    }

    @GetMapping("/historical/rates/{currency}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ForexRateResponse>>> getHistoricalRatesForCurrency(
            @PathVariable String currency,
            @RequestParam(defaultValue = "24") int hours) {
        try {
            if (hours <= 0 || hours > 168) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(ApiResponse.error("Hours parameter must be between 1 and 168 (1 week)"));
            }
            
            String currencyUpper = currency.toUpperCase();
            List<ForexRateResponse> rates = forexRateService.getHistoricalRatesForCurrency(currencyUpper, hours);
            
            if (rates.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("No historical data found for currency '" + currencyUpper + "' or currency not supported"));
            }
            
            String message = String.format("Historical rates for %s over the last %d hours retrieved successfully", 
                    currencyUpper, hours);
            return ResponseEntity.ok(ApiResponse.success(message, rates));
        } catch (Exception e) {
            logger.error("Error retrieving historical rates for currency {}: {}", currency, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to retrieve historical rates for currency: " + e.getMessage()));
        }
    }

    @PostMapping("/rates/refresh")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> refreshRates() {
        try {
            forexRateService.refreshAllRates();
            return ResponseEntity.ok(ApiResponse.success("Forex rates refresh initiated successfully", "Refresh completed"));
        } catch (Exception e) {
            logger.error("Error refreshing forex rates: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to refresh forex rates: " + e.getMessage()));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<String>> health() {
        return ResponseEntity.ok(ApiResponse.success("Forex Rate Aggregator API is running"));
    }

    @GetMapping("/currencies")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<String>>> getSupportedCurrencies() {
        List<String> supportedCurrencies = List.of("USD", "GBP", "ZAR");
        return ResponseEntity.ok(ApiResponse.success("Supported currencies retrieved successfully", supportedCurrencies));
    }
}