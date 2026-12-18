package dev.brisa.data;

import java.io.IOException;

/// The weather API returned an error or a response that could not be understood.
public class WeatherApiException extends IOException {

    public WeatherApiException(String message) {
        super(message);
    }

    public WeatherApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
