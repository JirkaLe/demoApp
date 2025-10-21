package com.example.demo;

import java.math.BigDecimal;
import java.time.Instant;

public record StockQuote(String symbol, BigDecimal price, String currency, Instant asOf) {
}
