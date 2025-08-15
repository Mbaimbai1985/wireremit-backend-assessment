package com.wiremit.forexrateaggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ForexRateResponse {
    private String currencyPair;
    private BigDecimal rate;
    private BigDecimal averageRate;
    private BigDecimal markupRate;
    private LocalDateTime timestamp;

    public ForexRateResponse() {}

    public ForexRateResponse(String currencyPair, BigDecimal rate, BigDecimal averageRate, BigDecimal markupRate, LocalDateTime timestamp) {
        this.currencyPair = currencyPair;
        this.rate = rate;
        this.averageRate = averageRate;
        this.markupRate = markupRate;
        this.timestamp = timestamp;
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

    public BigDecimal getAverageRate() {
        return averageRate;
    }

    public void setAverageRate(BigDecimal averageRate) {
        this.averageRate = averageRate;
    }

    public BigDecimal getMarkupRate() {
        return markupRate;
    }

    public void setMarkupRate(BigDecimal markupRate) {
        this.markupRate = markupRate;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}