package com.example.demo.product;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.example.demo.product.entity.ProductEntity;
import com.example.demo.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

/** 학습용 샘플 데이터. 서버 시작 시 DB가 비어 있으면 채워 넣는다. */
@Component
@RequiredArgsConstructor
public class ProductDataInit implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            return;
        }
        productRepository.saveAll(List.of(
            ProductEntity.builder().code("P-1001").name("울트라북 14인치").category("노트북").price(1490000).stock(12).build(),
            ProductEntity.builder().code("P-1002").name("게이밍 노트북 16인치").category("노트북").price(2190000).stock(3).build(),
            ProductEntity.builder().code("P-1003").name("무선 마우스").category("주변기기").price(29000).stock(150).build(),
            ProductEntity.builder().code("P-1004").name("기계식 키보드").category("주변기기").price(89000).stock(0).build(),
            ProductEntity.builder().code("P-1005").name("27인치 4K 모니터").category("모니터").price(450000).stock(7).build(),
            ProductEntity.builder().code("P-1006").name("32인치 커브드 모니터").category("모니터").price(520000).stock(25).build(),
            ProductEntity.builder().code("P-1007").name("USB-C 도킹 스테이션").category("주변기기").price(119000).stock(5).build(),
            ProductEntity.builder().code("P-1008").name("노이즈캔슬링 헤드셋").category("오디오").price(259000).stock(40).build()
        ));
    }
}