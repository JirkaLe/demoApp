package com.example.demo;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class StockPriceUnavailableException extends RuntimeException {

    public StockPriceUnavailableException(String message) {
        super(message);
    }

    public StockPriceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
