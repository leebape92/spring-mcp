package com.example.demo.weather.tool;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import com.example.demo.weather.GeoPoint;

@Component
public class LocationTool {

    @McpTool(name = "convert-coordinates", description = "도시명을 좌표로 변경합니다.", generateOutputSchema = true)
    public GeoPoint convertCoordinates(@McpToolParam(description = "조회할 도시 이름") String cityName) {
        GeoPoint point = GeoPoint.CITY_MAP.get(cityName);
        if (point == null) {
            throw new IllegalArgumentException("지원하지 않는 도시입니다: " + cityName);
        }

        return point;
    }
}
