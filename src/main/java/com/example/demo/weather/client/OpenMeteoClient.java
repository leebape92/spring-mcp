package com.example.demo.weather.client;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;

import lombok.extern.log4j.Log4j2;

@Component
@Log4j2
public class OpenMeteoClient {
    private final HttpClient http = HttpClient.newHttpClient();
    
    // forecast 예측
    public String forecast(double lat, double lon) {
        String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + lat
                + "&longitude=" + lon
                + "&current=temperature_2m,precipitation,weather_code" //temperature_2m:지면으로부터 2미터 높이의 대기 온도, precipitation:강수량, weather_code:날씨코드 //current객체 요청 보내야 응답도 옴
                + "&timezone=Asia%2FSeoul";

        String responseBody = getJson(url);
        return responseBody;
    }
    
    
    // geocoding 위치 정보를 토대로 위도와 경도 후보 조회
    public String searchLocation(String name) {
        String encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8);
        String url = "https://geocoding-api.open-meteo.com/v1/search"
                + "?name=" + encodedName
                + "&count=3" // 검색 결과로 받아올 최대 지역(위치) 개수
                + "&language=ko";

        String responseBody = getJson(url);
        return responseBody;
    }
    
    // 공통 HTTP GET 호출 메서드
    private String getJson(String url) {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            log.info("res ::: {}",res);
            
            String body = res.body();
            log.info("body ::: {}",body);
            
            return body;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Open-Meteo call error", e);
        }
    }
    
}
