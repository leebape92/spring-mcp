package com.example.demo.weather;

import java.util.HashMap;
import java.util.Map;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GeoPoint {

    public static final Map<String, GeoPoint> CITY_MAP = createCityMap();

    private final double latitude;
    private final double longitude;

    @Builder
    public GeoPoint(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    private static Map<String, GeoPoint> createCityMap() {
        Map<String, GeoPoint> cityMap = new HashMap<>();
        // 위도 경도
        cityMap.put("서울", GeoPoint.builder().latitude(37.5665).longitude(126.9780).build());
        cityMap.put("부산", GeoPoint.builder().latitude(35.1796).longitude(129.0756).build());
        cityMap.put("인천", GeoPoint.builder().latitude(37.4563).longitude(126.7052).build());
        cityMap.put("대구", GeoPoint.builder().latitude(35.8714).longitude(128.6014).build());
        cityMap.put("대전", GeoPoint.builder().latitude(36.3504).longitude(127.3845).build());
        cityMap.put("광주", GeoPoint.builder().latitude(35.1595).longitude(126.8526).build());
        cityMap.put("제주", GeoPoint.builder().latitude(33.4996).longitude(126.5312).build());
        return cityMap;
    }
}
