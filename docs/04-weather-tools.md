# 04. 날씨 Tool (외부 API 연동)

`weather` 패키지는 DB 없이 **외부 API(Open-Meteo)** 를 호출하는 Tool 2개를 제공합니다.

## 구성

| 클래스 | 역할 |
|---|---|
| `LocationTool` | `search-location` Tool. 도시명 → 위도/경도 후보 |
| `WeatherTool` | `get-current-weather` Tool. 위도/경도 → 현재 날씨 |
| `OpenMeteoClient` | Open-Meteo HTTP 호출 (Geocoding, Forecast) |

| Tool | 호출하는 API | 주요 파라미터 |
|---|---|---|
| `search-location` | `geocoding-api.open-meteo.com/v1/search` | `name`, `count=3`, `language=ko` |
| `get-current-weather` | `api.open-meteo.com/v1/forecast` | `latitude`, `longitude`, `current=temperature_2m,precipitation,weather_code` |

- `temperature_2m`: 지면 2m 높이의 기온 / `precipitation`: 강수량 / `weather_code`: WMO 날씨 코드
- 응답의 날씨 코드를 "대체로 맑음" 같은 문장으로 풀어주는 것은 서버가 아니라 **LLM**입니다. 서버는 JSON 원문만 반환합니다.

## "서울 날씨 알려줘"가 처리되는 과정

`get-current-weather`는 **도시 이름이 아니라 위도/경도**를 받습니다. 그래서 LLM이 먼저 좌표를 구해야 하고, 이를 위해 `search-location`이 있습니다.

```text
사용자: "서울 날씨 알려줘"

   1. Antigravity ──질문 + Tool 목록──▶ Gemini
   2. Gemini ──"search-location(name=서울) 호출해줘"──▶ Antigravity     (판단만)
   3. Antigravity ──tools/call search-location──▶ Spring ──Geocoding API──▶ Open-Meteo
   4. Open-Meteo ──위도/경도 후보 (최대 3개)──▶ Spring ──▶ Antigravity
   5. Antigravity ──결과──▶ Gemini
   6. Gemini ──"get-current-weather(위도, 경도) 호출해줘"──▶ Antigravity
   7. Antigravity ──tools/call get-current-weather──▶ Spring ──Forecast API──▶ Open-Meteo
   8. Open-Meteo ──현재 날씨 JSON──▶ Spring ──▶ Antigravity
   9. Antigravity ──결과──▶ Gemini
  10. Gemini ──최종 답변 (기온, 강수량, 날씨 상태)──▶ Antigravity ──▶ 사용자
```

## 실험: 명칭이 같은 도시를 물었을 때

오사카처럼 같은 이름의 도시/지역이 여러 개일 수 있는 경우를 요청했을 때, 서버 로그의 호출 순서는 다음과 같았습니다.

```
forecast(날씨)  →  search(도시) x2  →  forecast(날씨) x2
```

날씨 조회가 먼저 한 번 호출되고, 이후 도시 검색과 날씨 조회가 반복되었습니다.

### 원인

Spring AI MCP 서버가 Tool을 순서대로 실행하는 것이 아닙니다. **MCP 클라이언트의 LLM이 Tool의 description을 보고 호출 여부와 순서를 스스로 판단**합니다. description에 "좌표를 먼저 조회해야 한다"는 단서가 약하면 LLM이 순서를 다르게 판단할 수 있다고 보고, description을 구체화했습니다.

### 개선: description 구체화

`search-location`의 description을 아래처럼 보강했습니다.

```
명칭이 같은 도시가 있으므로 반드시 먼저 도시 또는 지역 이름으로 위도와 경도 후보 목록을 조회합니다.
```

핵심은 두 가지입니다.
- "명칭이 같은 도시가 있다"는 **이유**를 알려줌
- "**반드시 먼저**"라는 **순서**를 명시

**배운 점**: description은 "무엇을 하는가"뿐 아니라 **"언제, 어떤 순서로 쓰는가"** 까지 적어야 합니다. Tool 간의 선후 관계는 코드가 아니라 description으로 유도합니다.

## 개선 아이디어

- `get-current-weather`의 description도 보강: `오늘 날씨 정보를 가져올 수 있습니다.` → "위도/경도가 필요하며, 도시 이름만 알고 있다면 먼저 search-location으로 좌표를 조회하세요"처럼 두 Tool의 관계를 양쪽에 명시
- 후보가 여러 개일 때 "임의로 고르지 말고 사용자에게 어느 지역인지 되묻기"를 `search-location` description에 추가
- Forecast 호출의 `timezone=Asia/Seoul`이 고정되어 있음. 다른 시간대의 도시까지 지원하려면 `timezone=auto` 사용 검토
- 현재는 외부 API의 JSON 원문을 그대로 반환. 필요한 필드만 DTO로 가공하면 토큰 사용량과 정확도 면에서 유리
