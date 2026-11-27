# 05. 상품 Tool (DB 연동)

`product` 패키지는 MySQL의 상품 데이터를 **조회(3개)** 하고 **등록(1개)** 하는 Tool을 제공합니다.
기존 서비스 로직을 `@McpTool`로 감싸 자연어 인터페이스를 얹는, 실무에서 가장 흔한 형태를 학습하기 위한 예제입니다.

## 계층 구조

```text
LLM / Antigravity
   │ MCP Tool 호출
   ▼
ProductTool          @McpTool - LLM 요청 창구 (로직 없음)
   ▼
ProductService       검증 / 트랜잭션 / DTO 변환
   ▼
ProductRepository    Spring Data JPA
   ▼
MySQL (tb_product)

※ 결과는 ProductDto / ProductResultDto로 변환되어 위쪽(Tool)으로 반환됩니다.
```

| 계층 | 책임 |
|---|---|
| `ProductTool` | LLM 요청을 받아 Service에 위임 (로직 없음) |
| `ProductService` | 입력 검증, 트랜잭션, Entity → DTO 변환 |
| `ProductRepository` | 쿼리 메서드로 DB 접근 |
| `ProductEntity` | `tb_product` 테이블 매핑 |
| `ProductDto` / `ProductResultDto` | LLM에게 돌려줄 응답 (엔티티를 직접 노출하지 않음) |

기존 서비스 코드를 건드리지 않고 Tool 계층만 추가하면 되는 구조입니다.

## 테이블: `tb_product`

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | BIGINT PK (auto) | |
| `code` | VARCHAR, unique, not null | 상품 코드 (`P-1001` 형식) |
| `name` | VARCHAR, not null | 상품명 |
| `category` | VARCHAR, not null | 카테고리 |
| `price` | INT | 가격(원) |
| `stock` | INT | 재고 수량 |

`ddl-auto: update`로 자동 생성되며, `ProductDataInit`이 최초 1회 샘플 8건을 입력합니다.

## Tool 목록

| Tool | 구분 | 설명 | 사용 쿼리 메서드 |
|---|---|---|---|
| `search-products` | 조회 | 상품명/카테고리 키워드 검색 (최대 20건) | `findTop20ByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase` |
| `get-product-stock` | 조회 | 상품 코드로 1건 조회 | `findByCode` |
| `list-low-stock` | 조회 | 기준 수량 이하 상품 (재고 적은 순, 최대 20건) | `findTop20ByStockLessThanEqualOrderByStockAsc` |
| `add-product` | **쓰기** | 신규 상품 등록 | `existsByCode`, `save` |

결과를 최대 20건으로 제한한 이유는 LLM에 큰 결과를 그대로 주면 토큰 비용이 커지고 정확도가 떨어지기 때문입니다.

## 조회 흐름

"재고 10개 이하 상품 알려줘"

```text
사용자: "재고 10개 이하 상품 알려줘"

  1. Antigravity ──질문 + Tool 목록──▶ Gemini
  2. Gemini ──"list-low-stock(threshold=10) 호출해줘"──▶ Antigravity
  3. Antigravity ──tools/call──▶ ProductTool ──▶ ProductService.findLowStock(10)
  4. ProductService ──SELECT ... WHERE stock <= 10 ORDER BY stock LIMIT 20──▶ MySQL
  5. MySQL ──상품 목록──▶ ProductService ──ProductResultDto(count, items)──▶ Antigravity
  6. Antigravity ──결과──▶ Gemini
  7. Gemini ──자연어 답변──▶ Antigravity ──▶ 사용자
```

## 저장 흐름 (`add-product`)

"P-2000으로 아이폰17 추가해줘. 금액은 백만원, 재고는 100개"

```text
사용자: "P-2000으로 아이폰17 추가해줘. 금액은 백만원, 재고는 100개"

  1. Antigravity ──질문 + Tool 목록──▶ Gemini
  2. Gemini: 문장에서 파라미터 값 추출 (백만원 → 1000000)
     Gemini ──"add-product(P-2000, 아이폰17, 스마트폰, 1000000, 100) 호출해줘"──▶ Antigravity
  3. Antigravity ──tools/call add-product──▶ ProductTool ──▶ ProductService.addProduct()
  4. ProductService: 입력 검증 (코드 형식, 가격/재고 범위)
  5. ProductService ──existsByCode──▶ MySQL        (중복 확인)
  6. ProductService ──INSERT──▶ MySQL
  7. ProductService ──ProductDto──▶ Antigravity
  8. Antigravity ──결과──▶ Gemini ──등록 완료 안내──▶ 사용자
```

### LLM이 파라미터 값을 채우는 방법

`add-product`의 `@McpToolParam` description은 클라이언트에 전달되어 LLM이 값을 추출할 때 사용됩니다.

```json
{
  "name": "add-product",
  "inputSchema": {
    "type": "object",
    "properties": {
      "productCode": { "type": "string",  "description": "상품 코드 (형식: P-숫자4자리, 예: P-2000)" },
      "name":        { "type": "string",  "description": "상품명 (예: 아이폰17)" },
      "category":    { "type": "string",  "description": "카테고리 (예: 스마트폰, 노트북, 모니터, 주변기기, 오디오)" },
      "price":       { "type": "integer", "description": "가격. 원 단위 정수 (예: 백만원은 1000000)" },
      "stock":       { "type": "integer", "description": "재고 수량. 0 이상의 정수" }
    },
    "required": ["productCode", "name", "category", "price", "stock"]
  }
}
```

LLM은 **저장할 내용을 "인식"하는 것이 아니라, 사용자 문장에서 각 파라미터에 들어갈 값을 뽑아내는 것**입니다. 저장은 오직 `productRepository.save()`가 합니다.

| 정보 | 효과 |
|---|---|
| 파라미터 이름 (`price`) | 어떤 값인지 추측 |
| 타입 (`integer`) | 숫자로 변환 |
| description (`백만원은 1000000`) | 단위 변환 규칙 파악 |
| `required` | 누락되면 사용자에게 되묻기 |

## 쓰기 Tool 설계: "description으로 유도하고, 코드로 막는다"

LLM이 만든 값은 틀릴 수 있으므로 이중으로 방어합니다.

### 1) description으로 유도
```
상품 코드, 상품명, 카테고리, 가격, 재고를 사용자가 모두 명확히 지정한 경우에만 호출하세요.
하나라도 빠졌으면 임의로 추측하지 말고 호출 전에 사용자에게 먼저 물어보세요.
```

### 2) 서버에서 다시 검증 (`ProductService.addProduct`)

| 검증 | 기준 |
|---|---|
| 상품 코드 형식 | `^P-\d{4}$` |
| 상품명, 카테고리 | 공백 불가 |
| 가격 | 0 ~ 100,000,000 |
| 재고 | 0 ~ 10,000 |
| 중복 | `existsByCode` + DB `unique` 제약 |

검증 실패 시 `IllegalArgumentException`의 메시지가 LLM에게 전달되고, LLM이 사용자에게 이유를 설명합니다. 메시지를 구체적으로 쓰는 이유입니다.

### 3) 트랜잭션 분리
```java
@Service
@Transactional(readOnly = true)   // 기본은 조회 전용
public class ProductService {

    @Transactional                // 저장 메서드만 쓰기 허용
    public ProductDto addProduct(...) { ... }
}
```

## 테스트 시나리오

| 입력 | 기대 결과 |
|---|---|
| 노트북 뭐 있어? | `search-products` 호출, 2건 |
| P-1004 재고 알려줘 | 재고 0 |
| 재고가 5개 이하인 상품 | `list-low-stock`, 재고 적은 순 |
| P-2000으로 아이폰17 추가해줘. 백만원, 재고 100개 | 등록 성공, `price=1000000`, `stock=100` |
| (같은 요청 반복) | 이미 존재하는 상품 코드 오류 |
| P-20 코드로 상품 추가 | 코드 형식 오류 |
| 아이폰18 추가해줘 (정보 부족) | Tool 호출 전에 LLM이 누락 정보를 되물음 |

DB 확인:
```sql
SELECT * FROM mcp.tb_product WHERE code = 'P-2000';
```

## 한계와 운영 시 고려사항

| 항목 | 현재 | 운영 시 |
|---|---|---|
| 인증/인가 | `/mcp`에 인증 없음 | Spring Security + 토큰, 사용자 권한별 Tool 제한 |
| 쓰기 Tool 승인 | 클라이언트 동작에 의존 | 변경 Tool은 사용자 승인 단계 필수 |
| 동시성 | 같은 코드 동시 요청 시 unique 제약 위반이 DB 예외로 노출 | `DataIntegrityViolationException`을 잡아 동일한 메시지로 변환 |
| 프롬프트 인젝션 | 조회 데이터에 악의적 문장이 섞일 수 있음 | 민감한 Tool에 권한 제한과 승인 절차 |
| 감사 로그 | 없음 | 누가/언제/어떤 Tool을/어떤 인자로 호출했는지 기록 |
