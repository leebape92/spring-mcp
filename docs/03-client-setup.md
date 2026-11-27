# 03. 클라이언트 연동 (Antigravity)

## 연동 순서

```text
1. Node.js 설치
   ▼
2. Spring 서버 실행
   ▼
3. mcp_config.json 작성
   ▼
4. Antigravity 실행 / MCP 서버 새로고침
   ▼
5. Customizations > Installed > MCP Server 에서 Tool 확인
```

## 1. Node.js 설치

```cmd
winget install OpenJS.NodeJS.LTS
```
```cmd
node -v
npx -v
```

### 왜 Node.js가 필요한가

Spring 서버 때문이 아니라 **연결 브리지(`mcp-remote`) 때문**입니다.

- Antigravity는 설정의 `command`로 프로그램을 **직접 실행**하고 표준입출력(stdio)으로 통신하는 방식을 기준으로 합니다.
- 이 프로젝트의 서버는 **HTTP**(Streamable HTTP)로 떠 있습니다.
- 이 둘을 이어주는 어댑터가 npm 패키지 `mcp-remote`이고, 이를 실행하는 `npx` 명령이 Node.js에 포함되어 있습니다.

```text
Antigravity ──stdio──▶ mcp-remote (npx로 실행) ──HTTP──▶ Spring :8080/mcp
```

> 클라이언트 버전에 따라 HTTP 서버에 직접 연결하는 설정을 지원할 수도 있습니다. 이 프로젝트는 `mcp-remote` 브리지 방식으로 연동을 확인했습니다.

## 2. mcp_config.json 작성

**위치**: `C:\Users\<사용자이름>\.gemini\config\mcp_config.json`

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

### 역할

**Antigravity에게 "어떤 MCP 서버가 있고, 어떻게 접속하는지" 알려주는 설정 파일**입니다. Antigravity는 시작할 때 이 파일을 읽고 서버에 접속해 Tool 목록을 받아옵니다.

### 항목별 설명

| 항목 | 의미 |
|---|---|
| `mcpServers` | 연결할 MCP 서버들의 목록 |
| `leebape92-mcp` | 서버 **표시 이름**. 클라이언트 쪽에서 정하는 라벨이며 Spring 코드와 무관 (아무 이름이나 가능) |
| `command: "npx"` | 클라이언트가 서버(브리지)에 연결하기 위해 실행할 명령 |
| `-y` | `npx`가 패키지 설치 여부를 묻지 않고 진행 |
| `mcp-remote@latest` | stdio ↔ HTTP 브리지 패키지 |
| `http://localhost:8080/mcp` | 실제 Spring 서버 주소. **`application.yml`의 `mcp-endpoint`와 일치**해야 함 |

### 서버 설정과의 매칭

| 위치 | 설정 | 결과 |
|---|---|---|
| Spring `application.yml` | `mcp-endpoint: /mcp` + 포트 8080 | `http://localhost:8080/mcp` |
| Antigravity `mcp_config.json` | `args`의 URL | `http://localhost:8080/mcp` |

> `@latest`는 실행할 때마다 최신 버전을 받습니다. 정상 동작을 확인한 뒤에는 버전을 고정(`mcp-remote@x.y.z`)하면 의도치 않은 변경을 막을 수 있습니다.

## 3. 연결 확인

1. Spring 서버를 먼저 실행합니다. (`http://localhost:8080`)
2. Antigravity를 실행합니다.
3. **Customizations > Installed > MCP Server** 에서 확인합니다.
   - `mcp_config.json`에 적은 서버 이름(`leebape92-mcp`)이 보임
   - Spring 서버에 등록된 Tool 6개가 보임

이 목록은 클라이언트가 서버에 `tools/list` 요청을 보내 받아온 결과입니다.

## 문제 해결

| 증상 | 원인 | 해결 |
|---|---|---|
| 서버가 목록에 없음 / 연결 실패 | Spring 서버가 꺼져 있음 | 서버를 먼저 실행 |
| 연결 실패 | 포트 또는 `mcp-endpoint`와 URL 불일치 | 두 설정의 경로를 동일하게 수정 |
| `npx` 실행 오류 | Node.js 미설치 / PATH 미반영 | `node -v`, `npx -v` 확인, 터미널(또는 PC) 재시작 |
| Tool을 추가했는데 안 보임 | Tool 목록은 연결 시점에 수신 | 서버 재시작 후 Antigravity에서 MCP 서버 새로고침 |
| `mcp_config.json` 수정이 반영 안 됨 | 설정은 시작 시 로드됨 | MCP 서버 새로고침 또는 Antigravity 재시작 |
| 서버 오류 로그 확인 | - | Spring 콘솔 로그 (`logging.level.org.springframework.ai: DEBUG` 설정됨) |
