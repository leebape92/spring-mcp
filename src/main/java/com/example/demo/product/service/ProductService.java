package com.example.demo.product.service;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.product.dto.ProductDto;
import com.example.demo.product.dto.ProductResultDto;
import com.example.demo.product.entity.ProductEntity;
import com.example.demo.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)   // 조회 전용: 실수로 데이터가 바뀌는 것을 방지
public class ProductService {

    private final ProductRepository productRepository;
    
    private static final Pattern CODE_PATTERN = Pattern.compile("^P-\\d{4}$");
    private static final int MAX_PRICE = 100_000_000;   // 1억 원
    private static final int MAX_STOCK = 10_000;

    public ProductResultDto search(String keyword) {
        List<ProductEntity> products = productRepository.findTop20ByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(keyword, keyword);
        return toResultDto(products);
    }

    public ProductDto getByCode(String code) {
    	ProductEntity product = productRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 상품 코드입니다: " + code));
        return toDto(product);
    }

    public ProductResultDto findLowStock(int threshold) {
        List<ProductEntity> products = productRepository.findTop20ByStockLessThanEqualOrderByStockAsc(threshold);
        return toResultDto(products);
    }
    
    @Transactional   // 클래스의 readOnly=true를 이 메서드에서만 해제 (쓰기 가능)
    public ProductDto addProduct(String code, String name, String category, int price, int stock) {
        // 1) 입력 검증: LLM이 만든 값이라도 서버가 반드시 다시 확인한다.
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            throw new IllegalArgumentException("상품 코드는 'P-숫자4자리' 형식이어야 합니다. 예: P-2000 (입력값: " + code + ")");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("상품명은 비어 있을 수 없습니다.");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("카테고리는 비어 있을 수 없습니다.");
        }
        if (price < 0 || price > MAX_PRICE) {
            throw new IllegalArgumentException("가격은 0 이상 " + MAX_PRICE + " 이하여야 합니다. (입력값: " + price + ")");
        }
        if (stock < 0 || stock > MAX_STOCK) {
            throw new IllegalArgumentException("재고는 0 이상 " + MAX_STOCK + " 이하여야 합니다. (입력값: " + stock + ")");
        }

        // 2) 중복 확인 (DB의 unique 제약이 최후 방어선 역할도 한다)
        if (productRepository.existsByCode(code)) {
            throw new IllegalArgumentException("이미 존재하는 상품 코드입니다: " + code);
        }

        // 3) 저장
        ProductEntity saved = productRepository.save(ProductEntity.builder()
                .code(code)
                .name(name.trim())
                .category(category.trim())
                .price(price)
                .stock(stock)
                .build());

        return toDto(saved);
    }
    

    // ---- Entity -> DTO 변환 ----

    private ProductDto toDto(ProductEntity p) {
        return ProductDto.builder()
                .code(p.getCode())
                .name(p.getName())
                .category(p.getCategory())
                .price(p.getPrice())
                .stock(p.getStock())
                .build();
    }

    private ProductResultDto toResultDto(List<ProductEntity> products) {
        List<ProductDto> items = products.stream().map(this::toDto).toList();
        return ProductResultDto.builder()
                .count(items.size())
                .items(items)
                .build();
    }
}