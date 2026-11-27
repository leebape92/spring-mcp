package com.example.demo.weather.tool;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import com.example.demo.weather.client.OpenMeteoClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Component
@RequiredArgsConstructor
@Log4j2
public class WeatherTool {

	private final OpenMeteoClient client;

    @McpTool(name = "get-current-weather", description = "오늘 날씨 정보를 가져올 수 있습니다.")
    public String getCurrentWeather(@McpToolParam(description = "조회할 위치의 위도 값") double latitude, @McpToolParam(description = "조회할 위치의 경도 값") double longitude) {
        String weatherResult = client.forecast(latitude, longitude);
        log.info("weatherResult ::: {}",weatherResult);
        return weatherResult;
    }
}