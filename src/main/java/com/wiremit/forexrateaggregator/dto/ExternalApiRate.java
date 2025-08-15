package com.wiremit.forexrateaggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ExternalApiRate {
    private String source;
    private String currencyPair;
    private BigDecimal rate;
    private LocalDateTime timestamp;
    private boolean success;
    private String errorMessage;

    public ExternalApiRate() {}

    public ExternalApiRate(String source, String currencyPair, BigDecimal rate) {
        this.source = source;
        this.currencyPair = currencyPair;
        this.rate = rate;
        this.timestamp = LocalDateTime.now();
        this.success = true;
    }

    public ExternalApiRate(String source, String currencyPair, String errorMessage) {
        this.source = source;
        this.currencyPair = currencyPair;
        this.errorMessage = errorMessage;
        this.timestamp = LocalDateTime.now();
        this.success = false;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getCurrencyPair() {
        return currencyPair;
    }

    public void setCurrencyPair(String currencyPair) {
        this.currencyPair = currencyPair;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}