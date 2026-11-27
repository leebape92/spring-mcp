package com.example.demo.product.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.product.entity.ProductEntity;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    // 상품명 또는 카테고리에 키워드 포함 (대소문자 무시), 최대 20건
	// findTop20 : 상위20건 조회
	// By : 조회 조건 시작
	// NameContainingIgnoreCase : name 필드 LIKE %TEXT%
	// Or : 또는
	// CategoryContainingIgnoreCase : category 필드 LIKE %TEXT%
    List<ProductEntity> findTop20ByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(String name, String category);

    // 재고가 기준 이하인 상품, 재고 적은 순
    // StockLessThanEqual : stock <= ?
    List<ProductEntity> findTop20ByStockLessThanEqualOrderByStockAsc(int threshold);
    
    Optional<ProductEntity> findByCode(String code);

    boolean existsByCode(String code);
    
}