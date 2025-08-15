package com.wiremit.forexrateaggregator.repository;

import com.wiremit.forexrateaggregator.entity.ForexRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ForexRateRepository extends JpaRepository<ForexRate, Long> {
    
    @Query("SELECT f FROM ForexRate f WHERE f.currencyPair = :currencyPair ORDER BY f.timestamp DESC LIMIT 1")
    Optional<ForexRate> findLatestByCurrencyPair(@Param("currencyPair") String currencyPair);
    
    @Query("SELECT f FROM ForexRate f WHERE f.timestamp >= :fromDate ORDER BY f.timestamp DESC")
    List<ForexRate> findByTimestampAfter(@Param("fromDate") LocalDateTime fromDate);
    
    @Query("SELECT f FROM ForexRate f WHERE f.currencyPair = :currencyPair AND f.timestamp >= :fromDate ORDER BY f.timestamp DESC")
    List<ForexRate> findByCurrencyPairAndTimestampAfter(@Param("currencyPair") String currencyPair, @Param("fromDate") LocalDateTime fromDate);
    
    @Query("SELECT DISTINCT f.currencyPair FROM ForexRate f")
    List<String> findAllCurrencyPairs();
    
    @Query("SELECT f FROM ForexRate f WHERE f.currencyPair IN :currencyPairs ORDER BY f.timestamp DESC")
    List<ForexRate> findLatestRatesForPairs(@Param("currencyPairs") List<String> currencyPairs);
}