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
public class LocationTool {

    private final OpenMeteoClient client;

    @McpTool(name = "search-location", description = "명칭이 같은 도시가 있으므로 반드시 먼저 도시 또는 지역 이름으로 위도와 경도 후보 목록을 조회합니다.")
    public String searchLocation(@McpToolParam(description = "검색할 도시 또는 지역명") String name) {
        String locationResult = client.searchLocation(name);
        log.info("locationResult ::: {}",locationResult);
        return locationResult;
    }
}
