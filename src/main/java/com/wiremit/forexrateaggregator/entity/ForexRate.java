package com.wiremit.forexrateaggregator.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "forex_rates",
        indexes = {
                @Index(name = "idx_currency_pair_timestamp", columnList = "currency_pair, timestamp"),
                @Index(name = "idx_timestamp", columnList = "timestamp")
        }
)
public class ForexRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Works with H2 & MySQL
    private Long id;

    @Column(name = "currency_pair", nullable = false, length = 10)
    private String currencyPair;

    @Column(name = "rate", nullable = false, precision = 19, scale = 6)
    private BigDecimal rate;

    @Column(name = "average_rate", nullable = false, precision = 19, scale = 6)
    private BigDecimal averageRate;

    @Column(name = "markup_rate", nullable = false, precision = 19, scale = 6)
    private BigDecimal markupRate;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;
    @Lob
    @Column(name = "source_rates")
    private String sourceRates;

    public ForexRate() {}

    public ForexRate(String currencyPair, BigDecimal rate, BigDecimal averageRate,
                     BigDecimal markupRate, String sourceRates) {
        this.currencyPair = currencyPair;
        this.rate = rate;
        this.averageRate = averageRate;
        this.markupRate = markupRate;
        this.sourceRates = sourceRates;
        this.timestamp = LocalDateTime.now();
    }

    @PrePersist
    public void prePersist() {
        if (this.timestamp == null) {
            this.timestamp = LocalDateTime.now();
        }
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCurrencyPair() { return currencyPair; }
    public void setCurrencyPair(String currencyPair) { this.currencyPair = currencyPair; }

    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }

    public BigDecimal getAverageRate() { return averageRate; }
    public void setAverageRate(BigDecimal averageRate) { this.averageRate = averageRate; }

    public BigDecimal getMarkupRate() { return markupRate; }
    public void setMarkupRate(BigDecimal markupRate) { this.markupRate = markupRate; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getSourceRates() { return sourceRates; }
    public void setSourceRates(String sourceRates) { this.sourceRates = sourceRates; }
}
