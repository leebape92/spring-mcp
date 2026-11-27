# 02. 아키텍처와 통신 흐름

## 구성 요소와 역할

| 구성 요소 | 역할 | 이 프로젝트에서 |
|---|---|---|
| **LLM** | 추론과 판단. 어떤 Tool을 어떤 인자로 호출할지 결정 | Gemini |
| **MCP 클라이언트(호스트)** | 사용자 UI 제공, LLM과 MCP 서버 사이를 중계, 실제 Tool 호출 수행 | Antigravity IDE |
| **브리지** | stdio ↔ HTTP 변환 | `mcp-remote` (Node.js) |
| **MCP 서버** | Tool 목록 제공, Tool 실행 | Spring Boot (직접 구현) |
| **데이터 소스** | 실제 데이터 | Open-Meteo API, MySQL |

> **핵심**: LLM은 Java 메서드를 직접 실행하지 못합니다. LLM은 "이 Tool을 이 값으로 호출해달라"는 **요청서만 작성**하고, 실제 호출은 **클라이언트가 대신** 합니다.

## 전체 구조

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

## 통신 흐름: 준비 단계와 실행 단계

### 1) 준비 단계 (서버 연결 시 1회)

Antigravity가 시작되면 `mcp_config.json`을 읽고 MCP 서버에 연결해 Tool 목록을 받아 둡니다.

### 2) 실행 단계 (질문할 때마다)

```text
[준비 단계] 연결 시 1회

  1. Antigravity ──서버 실행 (npx)──▶ mcp-remote
  2. mcp-remote ──initialize──▶ Spring MCP 서버
  3. Antigravity ──tools/list──▶ mcp-remote ──▶ Spring MCP 서버
  4. Spring MCP 서버 ──Tool 목록 (name, description, inputSchema)──▶ Antigravity


[실행 단계] 질문할 때마다

  1. 사용자 ──자연어 질문──▶ Antigravity
  2. Antigravity ──질문 + Tool 목록──▶ Gemini
  3. Gemini ──"이 Tool을 이 인자로 호출해줘"──▶ Antigravity     ※ 판단만 하고 실행은 하지 않음
  4. Antigravity ──tools/call──▶ mcp-remote ──HTTP POST /mcp──▶ Spring MCP 서버
  5. Spring MCP 서버: @McpTool 메서드 실행
  6. Spring MCP 서버 ──실행 결과──▶ Antigravity
  7. Antigravity ──결과──▶ Gemini
  8. Gemini ──최종 답변 문장──▶ Antigravity ──▶ 사용자
```

### LLM은 무엇을 보고 Tool을 고르나

서버가 클라이언트에게 주는 Tool 정보(`tools/list` 응답)는 아래와 같은 JSON Schema 형태입니다. `@McpTool`, `@McpToolParam`에 적은 내용이 그대로 들어갑니다.

```json
{
  "name": "get-current-weather",
  "description": "오늘 날씨 정보를 가져올 수 있습니다.",
  "inputSchema": {
    "type": "object",
    "properties": {
      "latitude":  { "type": "number", "description": "조회할 위치의 위도 값" },
      "longitude": { "type": "number", "description": "조회할 위치의 경도 값" }
    },
    "required": ["latitude", "longitude"]
  }
}
```

| 정보 | LLM이 하는 일 |
|---|---|
| Tool `description` | 이 질문에 쓸 Tool인지 판단 (Tool 선택) |
| 파라미터 이름/타입 | 어떤 값을 어떤 형태로 채울지 결정 |
| 파라미터 `description` | 값의 형식, 단위, 예시 파악 |
| `required` | 필수 값이 빠졌는지 판단 (없으면 사용자에게 되묻기) |

그래서 **description이 곧 Tool 선택의 핵심 근거**입니다. 키워드 일치가 아니라 의미 기반 매칭이므로, 입력/출력과 "언제 쓰는지"를 구체적으로 적을수록 정확해집니다.

> 클라이언트에 따라 Tool 실행 전에 사용자 승인을 요구할 수 있습니다. 실행 권한은 LLM이 아니라 클라이언트와 사용자에게 있습니다.

## 엔드포인트 (`mcp-endpoint`)

### 별도 Controller를 만들어야 하나요?

아니요. `spring-ai-starter-mcp-server-webmvc`가 설정값(`mcp-endpoint`)대로 **엔드포인트를 자동 등록**합니다. 이 프로젝트에는 `/mcp`를 처리하는 Controller가 없습니다.

`@McpTool` 메서드에 `/mcp`와 관련된 내용이 없는 이유는 역할이 다르기 때문입니다.

| | 역할 |
|---|---|
| `mcp-endpoint: /mcp` | **통신 창구**: 클라이언트의 모든 MCP 요청이 들어오는 단일 URL |
| `@McpTool` | **기능 목록**: 창구로 들어온 요청 중 어떤 메서드를 실행할지 결정 |

클라이언트는 이 하나의 URL로 `tools/list`(목록 조회), `tools/call`(실행) 등 모든 요청을 보내고, Spring AI가 내용을 보고 해당 `@McpTool` 메서드로 연결합니다. (세션도 이 계층에서 관리)

### `/test` 같은 다른 경로도 가능한가요?

가능합니다. 단, **서버 설정과 클라이언트 설정이 반드시 일치**해야 합니다.

```text
Spring (application.yml)         mcp-endpoint: /mcp
                                         ↓  포트 8080과 합쳐져서
                                 http://localhost:8080/mcp
                                         ↑  이 URL이 서로 같아야 연결됨
Antigravity (mcp_config.json)   args: "http://localhost:8080/mcp"
```

`/test`로 바꾸면 `mcp_config.json`의 URL도 `http://localhost:8080/test`로 바꾸고, Antigravity에서 MCP 서버를 새로고침(또는 재시작)해야 반영됩니다.

## 이 프로젝트에서 확인한 점

- Tool 호출은 항상 **LLM의 재량**입니다. 서버가 순서를 정해 실행하는 것이 아니라, LLM이 description을 보고 호출 여부와 순서를 판단합니다. ([04. 날씨 Tool](04-weather-tools.md)에서 실제 로그로 확인)
- Tool 목록은 **연결 시점**에 받아옵니다. 서버 코드를 바꿔 Tool을 추가/수정했다면 서버 재시작 후 클라이언트에서 MCP 서버를 새로고침해야 합니다.
