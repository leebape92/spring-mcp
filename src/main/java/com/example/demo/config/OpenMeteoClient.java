package com.example.demo.config;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.springframework.stereotype.Component;

@Component
public class OpenMeteoClient {
    private final HttpClient http = HttpClient.newHttpClient();

    public String forecast(double lat, double lon) {
        String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + lat
                + "&longitude=" + lon
                + "&current=temperature_2m,precipitation,weather_code"
                + "&timezone=Asia%2FSeoul";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            
            return res.body(); // JSON 문자열 그대로 반환
        } catch (IOException | InterruptedException e) {

            throw new IllegalStateException("Open-Meteo call error", e);
        }
    }
}
