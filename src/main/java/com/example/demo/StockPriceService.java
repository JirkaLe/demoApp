package com.example.demo;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class StockPriceService {

    private static final String AAPL_SYMBOL = "AAPL";
    private static final String STOOQ_URL =
            "https://stooq.com/q/l/?s=aapl.us&i=5";

    private final RestTemplate restTemplate;

    public StockPriceService(RestTemplateBuilder restTemplateBuilder) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(5))
                .defaultHeader(HttpHeaders.USER_AGENT, "Mozilla/5.0 (compatible; DemoApp/1.0)")
                .defaultHeader(HttpHeaders.ACCEPT, "text/csv")
                .additionalMessageConverters(new StringHttpMessageConverter(StandardCharsets.UTF_8))
                .build();
    }

    public StockQuote fetchCurrentPrice() {
        try {
            String responseBody = restTemplate.getForObject(STOOQ_URL, String.class);
            if (responseBody == null || responseBody.isBlank()) {
                throw new StockPriceUnavailableException("Quote response is empty");
            }

            String[] lines = responseBody.strip().split("\\R");
            if (lines.length == 0) {
                throw new StockPriceUnavailableException("Quote response missing data rows");
            }

            String[] columns = lines[0].split(",");
            if (columns.length < 8) {
                throw new StockPriceUnavailableException("Unexpected quote response format");
            }

            BigDecimal price = parsePrice(columns[6]);
            Instant asOf = parseTimestamp(columns[1], columns[2]);

            return new StockQuote(AAPL_SYMBOL, price, "USD", asOf);
        } catch (RestClientException e) {
            throw new StockPriceUnavailableException("Failed to call quote service", e);
        } catch (Exception e) {
            throw new StockPriceUnavailableException("Failed to parse quote service response", e);
        }
    }

    private BigDecimal parsePrice(String priceColumn) {
        try {
            if ("N/A".equalsIgnoreCase(priceColumn)) {
                throw new StockPriceUnavailableException("Price field is not available");
            }
            return new BigDecimal(priceColumn);
        } catch (NumberFormatException ex) {
            throw new StockPriceUnavailableException("Price field has invalid format", ex);
        }
    }

    private Instant parseTimestamp(String dateColumn, String timeColumn) {
        try {
            if ("N/A".equalsIgnoreCase(dateColumn) || "N/A".equalsIgnoreCase(timeColumn)) {
                return Instant.now();
            }

            LocalDate date = LocalDate.parse(dateColumn, DateTimeFormatter.BASIC_ISO_DATE);
            LocalTime time = LocalTime.parse(timeColumn, DateTimeFormatter.ofPattern("HHmmss"));
            ZonedDateTime zonedDateTime = LocalDateTime.of(date, time)
                    .atZone(ZoneId.of("America/New_York"));
            return zonedDateTime.toInstant();
        } catch (Exception ex) {
            return Instant.now();
        }
    }
}
