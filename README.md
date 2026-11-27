# spring-mcp

Spring AI로 만든 **MCP(Model Context Protocol) 서버**입니다.
날씨 조회(외부 API)와 상품 재고 조회/등록(MySQL) 기능을 Tool로 제공하고, **Antigravity IDE**에서 자연어로 호출합니다.

> "서울 날씨 알려줘", "P-2000으로 아이폰17 추가해줘" 같은 자연어 요청을 LLM이 해석해 Spring 서버의 메서드를 호출하게 만드는 것이 목표입니다.

## 동작 구조

```text
사용자
  │ 자연어 질문
  ▼
Antigravity (MCP 클라이언트) ◀──── 질문 + Tool 목록 / 호출 요청 ────▶ Gemini (LLM)
  │
  │ stdio
  ▼
mcp-remote (Node.js 브리지)
  │
  │ HTTP POST /mcp
  ▼
Spring Boot MCP 서버 (localhost:8080)
  ├──▶ Open-Meteo API   (HTTP)
  └──▶ MySQL            (JPA)
```

- **LLM(Gemini)** 은 어떤 Tool을 어떤 값으로 호출할지 *판단만* 합니다.
- **Antigravity** 가 그 요청을 받아 *실제로 Spring 서버를 호출* 합니다.
- **Spring 서버** 는 Tool 목록을 제공하고, 호출되면 *비즈니스 로직을 실행* 합니다.

자세한 통신 흐름은 [docs/02-architecture.md](docs/02-architecture.md)를 참고하세요.

## 제공 Tool

| Tool | 패키지 | 설명 | 인자 |
|---|---|---|---|
| `search-location` | weather | 도시/지역명으로 위도·경도 후보 조회 (Open-Meteo Geocoding) | `name` |
| `get-current-weather` | weather | 위도·경도로 현재 날씨 조회 (Open-Meteo Forecast) | `latitude`, `longitude` |
| `search-products` | product | 상품명/카테고리 키워드 검색 | `keyword` |
| `get-product-stock` | product | 상품 코드로 가격·재고 조회 | `productCode` |
| `list-low-stock` | product | 기준 수량 이하 재고 상품 조회 | `threshold` |
| `add-product` | product | 신규 상품 등록 (**쓰기**) | `productCode`, `name`, `category`, `price`, `stock` |

## 기술 스택

| 구분 | 내용 |
|---|---|
| Language / Build | Java 17, Gradle |
| Framework | Spring Boot 4.1.x, Spring AI 2.0.x (`spring-ai-starter-mcp-server-webmvc`) |
| Transport | MCP Streamable HTTP (`/mcp`) |
| DB | MySQL 8, Spring Data JPA |
| 외부 API | Open-Meteo (Geocoding, Forecast) - API Key 불필요 |
| MCP Client | Antigravity IDE + `mcp-remote` (Node.js) |
| 선택 | Ollama (`/api/chat` LLM 연동 실습용, MCP 동작과 무관) |

## 빠른 시작

### 1. 준비물
JDK 17, MySQL 8, Node.js LTS, Antigravity IDE

### 2. DB 생성
```sql
CREATE DATABASE mcp DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
테이블(`tb_product`)은 JPA(`ddl-auto: update`)가 자동 생성하고, 샘플 상품 8건은 최초 실행 시 `ProductDataInit`이 입력합니다.

### 3. 환경 변수 설정
| 변수 | 기본값 | 설명 |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/mcp?...` | DB 접속 URL |
| `DB_USERNAME` | `root` | DB 계정 |
| `DB_PASSWORD` | (없음, 필수) | DB 비밀번호 |

```powershell
# PowerShell 예시
$env:DB_PASSWORD="your-password"
```

### 4. 서버 실행
```bash
./gradlew bootRun        # Windows: gradlew.bat bootRun
```
`http://localhost:8080/mcp` 가 MCP 엔드포인트로 열립니다. (별도 Controller를 만들 필요 없음)

### 5. Antigravity 연결
`C:\Users\<사용자이름>\.gemini\config\mcp_config.json`

```json
{
  "mcpServers": {
    "leebape92-mcp": {
      "command": "npx",
      "args": ["-y", "mcp-remote@latest", "http://localhost:8080/mcp"]
    }
  }
}
```
Antigravity > Customizations > Installed > MCP Server 에서 서버와 Tool 6개가 보이면 성공입니다.
자세한 설정과 문제 해결은 [docs/03-client-setup.md](docs/03-client-setup.md)를 참고하세요.

## 이렇게 물어보세요

| 입력 | 호출되는 Tool |
|---|---|
| 서울 날씨 알려줘 | `search-location` → `get-current-weather` |
| 노트북 뭐 있어? | `search-products` |
| P-1004 재고 있어? | `get-product-stock` |
| 재고 10개 이하 상품 알려줘 | `list-low-stock` |
| P-2000으로 아이폰17 추가해줘. 백만원, 재고 100개 | `add-product` |

## 문서

| 문서 | 내용 |
|---|---|
| [01. 개념 정리](docs/01-concepts.md) | LLM, MCP, Tool, 전송 방식, 기술 선택 이유 |
| [02. 아키텍처와 통신 흐름](docs/02-architecture.md) | 역할 구분, 시퀀스 다이어그램, 엔드포인트 |
| [03. 클라이언트 연동](docs/03-client-setup.md) | mcp_config.json, Node.js, 문제 해결 |
| [04. 날씨 Tool](docs/04-weather-tools.md) | 외부 API 연동, Tool 연계 호출, description 튜닝 |
| [05. 상품 Tool (DB)](docs/05-product-db-tools.md) | 계층 구조, 조회/저장, 검증, 보안 고려사항 |

## 프로젝트 구조

```
src/main/java/com/example/demo
├─ SpringMcpApplication.java
├─ weather
│  ├─ tool      LocationTool, WeatherTool
│  └─ client    OpenMeteoClient      # open-meteo API 호출
├─ product
│  ├─ tool      ProductTool          # MCP Tool (LLM 요청 창구)
│  ├─ service   ProductService       # 검증, 트랜잭션, DTO 변환
│  ├─ repository ProductRepository   # Spring Data JPA
│  ├─ entity    ProductEntity        # tb_product
│  ├─ dto       ProductDto, ProductResultDto
│  └─ ProductDataInit                # 샘플 데이터
└─ chat                              # MCP와 별개: Ollama 직접 호출 실습
```