package com.example.demo.product.dto;

import lombok.Builder;
import lombok.Getter;

/** 상품 1건 응답. 필드만 가진 단순 DTO. */
@Getter
public class ProductDto {

    private final String code;
    private final String name;
    private final String category;
    private final int price;
    private final int stock;

    @Builder
    public ProductDto(String code, String name, String category, int price, int stock) {
        this.code = code;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
    }
}