package com.example.demo.product.tool;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import com.example.demo.product.dto.ProductDto;
import com.example.demo.product.dto.ProductResultDto;
import com.example.demo.product.service.ProductService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductTool {

    private final ProductService productService;

    @McpTool(name = "search-products", description = "상품명 또는 카테고리에 키워드가 포함된 상품을 검색합니다. 가격과 재고 수량을 함께 반환합니다. 예: 노트북, 마우스, 모니터")
    public ProductResultDto searchProducts(@McpToolParam(description = "검색 키워드 (상품명 또는 카테고리의 일부)") String keyword) {
        return productService.search(keyword);
    }

    @McpTool(name = "get-product-stock", description = "상품 코드로 특정 상품 한 개의 가격과 재고 수량을 조회합니다. 상품 코드는 'P-1001' 형식입니다. 코드를 모르면 search-products를 먼저 사용하세요.")
    public ProductDto getProductStock(@McpToolParam(description = "상품 코드 (예: P-1001)") String productCode) {
        return productService.getByCode(productCode);
    }

    @McpTool(name = "list-low-stock", description = "재고가 기준 수량 이하인 상품 목록을 재고가 적은 순서로 반환합니다. 재고 부족, 발주 필요 상품을 확인할 때 사용합니다.")
    public ProductResultDto listLowStock(
            @McpToolParam(description = "재고 기준 수량. 이 수량 이하인 상품을 조회합니다. 예: 10") int threshold) {
        return productService.findLowStock(threshold);
    }
    
    
    @McpTool(
    		name = "add-product",
    		description = "새 상품을 DB에 등록합니다. 상품 코드는 'P-숫자4자리' 형식이며 이미 존재하는 코드는 사용할 수 없습니다. "
                        + "상품 코드, 상품명, 카테고리, 가격, 재고를 사용자가 모두 명확히 지정한 경우에만 호출하세요. "
                        + "하나라도 빠졌으면 임의로 추측하지 말고 호출 전에 사용자에게 먼저 물어보세요."
    		)
   public ProductDto addProduct(
           @McpToolParam(description = "상품 코드 (형식: P-숫자4자리, 예: P-2000)") String productCode,
           @McpToolParam(description = "상품명 (예: 아이폰17)") String name,
           @McpToolParam(description = "카테고리 (예: 스마트폰, 노트북, 모니터, 주변기기, 오디오)") String category,
           @McpToolParam(description = "가격. 원 단위 정수 (예: 백만원은 1000000)") int price,
           @McpToolParam(description = "재고 수량. 0 이상의 정수") int stock) {
       return productService.addProduct(productCode, name, category, price, stock);
   }
    
}