package com.wiremit.forexrateaggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ForexRateAggregatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(ForexRateAggregatorApplication.class, args);
    }
}