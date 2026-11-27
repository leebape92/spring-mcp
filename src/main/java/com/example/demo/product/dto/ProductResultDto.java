package com.example.demo.product.dto;

import java.util.List;

import lombok.Builder;
import lombok.Getter;

/** 상품 목록 응답. 건수를 함께 주면 LLM이 "몇 건 찾았는지" 말하기 쉽다. */
@Getter
public class ProductResultDto {

    private final int count;
    private final List<ProductDto> items;

    @Builder
    public ProductResultDto(int count, List<ProductDto> items) {
        this.count = count;
        this.items = items;
    }
}