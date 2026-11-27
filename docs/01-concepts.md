# 01. 개념 정리

MCP 서버를 만들기 전에 정리한 용어와 기술 선택 이유입니다.

## LLM

Large Language Model(대규모 언어 모델)의 약자로, 방대한 텍스트를 학습해 사람의 언어를 이해하고 문장을 생성하는 AI 모델입니다. (예: Gemini, Claude, GPT)

LLM은 **학습된 지식으로 답하는 것**이 본업이라, 그 자체로는 다음을 할 수 없습니다.

- 오늘의 날씨 같은 실시간 정보 조회
- 사내 DB 조회/저장
- 외부 시스템 호출

## MCP

Model Context Protocol의 약자로, **AI 앱이 외부 데이터와 기능에 접근하는 방식을 표준화한 개방형 프로토콜**입니다. 2024년 11월 Anthropic이 공개했고, 여러 언어의 SDK가 제공됩니다.

### 왜 표준이 필요한가

표준이 없으면 AI 앱마다 연동 코드를 따로 만들어야 합니다.

```text
[MCP 이전] 연동 개수 = AI 앱 수 x 시스템 수 (N x M)

  AI 앱 A ───▶ 시스템 1
  AI 앱 A ───▶ 시스템 2
  AI 앱 B ───▶ 시스템 1
  AI 앱 B ───▶ 시스템 2


[MCP 이후] 연동 개수 = AI 앱 수 + 시스템 수 (N + M)

  AI 앱 A --+
            +--> MCP 표준 --+--> 시스템 1
  AI 앱 B --+               +--> 시스템 2
```

MCP 서버를 한 번 만들면 MCP를 지원하는 어떤 클라이언트(Antigravity, Claude Desktop, Cursor 등)에서도 설정만으로 사용할 수 있습니다. USB-C 포트처럼 규격이 같아서 꽂기만 하면 되는 구조입니다.

### MCP는 "자연어를 변환해주는 통역사"가 아닙니다

처음에는 "MCP가 사람 말을 서버가 이해하는 형태로 바꿔준다"고 이해하기 쉬운데, 역할을 나누면 다음과 같습니다.

| 하는 일 | 담당 |
|---|---|
| 자연어("서울 날씨 알려줘")를 해석해 어떤 Tool을 어떤 값으로 부를지 결정 | **LLM** |
| 그 결정을 구조화된 요청(JSON-RPC)으로 서버에 전달하고 결과를 받아옴 | **MCP (규약)** + 클라이언트 |
| 실제 로직 실행 | **MCP 서버 (Spring)** |

즉 **자연어를 구조화된 호출로 바꾸는 건 LLM**이고, MCP는 그 호출을 **주고받는 방법을 정해둔 규약**입니다.

### MCP가 정의하는 기능

| 구분 | 설명 | 이 프로젝트 |
|---|---|---|
| **Tool** | LLM이 호출할 수 있는 함수 (조회, 저장 등 동작 수행) | 사용 (6개) |
| Resource | 읽기용 데이터 (파일, 문서 등) | 사용 안 함 |
| Prompt | 재사용 가능한 프롬프트 템플릿 | 사용 안 함 |

## 전송 방식 (Transport)

클라이언트와 MCP 서버가 어떤 통로로 메시지를 주고받는지에 대한 규격입니다.

| 방식 | 특징 | 용도 |
|---|---|---|
| **stdio** | 클라이언트가 서버 프로그램을 직접 실행하고 표준입출력으로 통신 | 로컬 전용 |
| **Streamable HTTP** | 단일 HTTP 엔드포인트에서 요청/응답과 스트리밍을 모두 처리 | 원격/서버형 |

> 이전 규격인 HTTP + SSE(엔드포인트 2개)는 Streamable HTTP로 대체되었습니다.

**이 프로젝트의 선택: Streamable HTTP**
Spring Boot의 웹 서버 구조에 익숙하고, `/mcp` 같은 HTTP 엔드포인트로 구성하면 로그 확인, 모니터링, 배포 등 운영 관점에서도 직관적이기 때문입니다.

```yaml
spring:
  ai:
    mcp:
      server:
        protocol: STREAMABLE
        streamable-http:
          mcp-endpoint: /mcp
```

## 기술 선택 이유: Spring Boot 4.x + Spring AI 2.x

- Spring Boot 기반 프로젝트에서 MCP 서버를 어노테이션(`@McpTool`)으로 간단히 만들 수 있어 **Spring AI**를 선택했습니다.
- **Spring AI 2.x**를 사용하기 위해 **Spring Boot 4.x** 를 선택했습니다. (Spring AI 2.x는 Boot 4.x 기반)

## LLM 연동 실습과 MCP는 방향이 반대입니다

이 프로젝트에는 `/api/chat`(Ollama 직접 호출)도 있는데, MCP와는 **역할이 반대**입니다.

```text
[chat 패키지] LLM 연동 실습 - Spring이 LLM을 호출 (Spring = 클라이언트)

  Spring 앱 ──질문──▶ Ollama (llama3.2)
  Spring 앱 ◀──답변── Ollama


[MCP 서버] LLM 쪽에서 Spring을 호출 (Spring = 서버)

  Antigravity ──Tool 호출──▶ Spring 앱
```

| | chat (Ollama) | MCP 서버 |
|---|---|---|
| Spring 앱의 역할 | LLM을 **호출하는 쪽** (클라이언트) | Tool을 **제공하는 쪽** (서버) |
| 목적 | LLM에 질문하고 답변 받기 | LLM이 내 기능을 사용하게 하기 |
| 서로 연결되어 있나 | 아니오 (독립된 기능) | 아니오 |
