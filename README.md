# 대한민국 역대 대통령 데이터 아카이브 (President API)

[서비스](https://www.ujoorr.site) · [개발 블로그](https://ujo-orr.tistory.com/category/FullStack%20Project/President%20API) · [GitHub 저장소](https://github.com/ujo-orr/president-api/tree/JAVA)

대한민국 역대 대통령 13명의 재임 기록, 주요 사건과 발언을 제공하는 읽기 전용 웹 서비스입니다. 대통령기록관과 국가기록원 등 공적 자료를 바탕으로 기록을 정리하고, 역사적 사실과 사법적 판단, 제작자·AI 평가를 구분합니다. 방문자는 점수의 근거가 된 사건과 원문을 직접 살펴보고 판단할 수 있습니다.

React·TypeScript, Spring Boot, MySQL을 사용한 풀스택 개인 프로젝트입니다. 데이터 수집과 평가 산식 작성부터 REST API, 화면 구현, Mac mini 운영 서버 구축과 복구 검증까지 수행했습니다.

## 실행 화면

[메인](https://www.ujoorr.site/) · [대통령 연대기](https://www.ujoorr.site/#chronology) · [상세 프로필](https://www.ujoorr.site/presidents/syngman-rhee) · [레이더 차트](https://www.ujoorr.site/presidents/syngman-rhee#presidency-facts-heading) · [흥망성쇠 기록](https://www.ujoorr.site/presidents/syngman-rhee#president-timeline-heading) · [주요 사건 및 발언](https://www.ujoorr.site/presidents/syngman-rhee#public-events-heading) · [평가 근거](https://www.ujoorr.site/presidents/syngman-rhee/evaluation-methods)

<details>
<summary>로컬 검증 캡처 5장</summary>

| 메인 | 대통령 연대기 |
| --- | --- |
| ![프로젝트 메인 화면](capture/chapter-13-01-home.jpg) | ![첫 취임순으로 정렬된 대통령 연대기](capture/chapter-13-02-chronology.jpg) |

| 대통령 상세 프로필 | 평가 근거 | 모바일 상세 |
| --- | --- | --- |
| ![이승만 대통령 상세 프로필](capture/chapter-13-04-detail-desktop.jpg) | ![분야별 점수와 사건별 평가 근거](capture/chapter-13-05-evaluation.jpg) | ![모바일 대통령 상세 화면](capture/chapter-13-03-detail-mobile.jpg) |

</details>

## 기술 스택

| 분류 | 기술 |
| --- | --- |
| Language | Java 21, TypeScript 5.9.3, Python 3.13 |
| Frontend | React 19.3.1, React Router 7.18.7, Vite 8.3.8, Node.js 24.22.3 (Docker 빌드) |
| Backend | Spring Boot 3.5.16, Spring Framework 6.2.19의 JdbcClient, Jackson JsonNode, Spring WebSocket |
| Database | MySQL 8.4.13.1, Flyway 11.7.2 |
| Infrastructure | Mac mini M2 ARM64, Docker Desktop, Docker Compose, Nginx 1.30.8, Cloudflare Tunnel |
| Test & Quality | JUnit Jupiter 5.12.2, Python unittest, Node.js 테스트 러너, ESLint 9.39.1, Trivy 0.76.2 |
| AI Tools | GPT, Codex |

Flyway, Spring Framework, JUnit 버전은 Spring Boot 3.5.16에서 관리하는 버전입니다. [백엔드 설정](backend/pom.xml) · [프런트엔드 설정](frontend/package.json) · [Spring Boot 의존성 관리](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/3.5.16/spring-boot-dependencies-3.5.16.pom)

## 시스템 아키텍처

```mermaid
flowchart LR
    Browser["Client Browser"] <-->|HTTPS / WSS| Edge["Cloudflare Edge"]
    Edge <-->|Cloudflare Tunnel| Connector
    subgraph Mac["Mac mini M2 ARM64"]
        Connector["cloudflared"]
        subgraph Docker["Docker Compose"]
            Nginx["Nginx Reverse Proxy"]
            React["React 정적 파일"]
            Spring["Spring Boot<br/>REST API · WebSocket"]
            Flyway["Flyway Migration<br/>별도 작업 컨테이너"]
            MySQL["MySQL"]
            Volume["Docker Volume"]
            Nginx -->|정적 파일 제공| React
            Nginx -->|HTTP / WebSocket Upgrade| Spring
            Spring -->|읽기 전용 JDBC| MySQL
            Flyway -->|스키마 및 데이터 적용| MySQL
            Flyway -.->|완료 후 API 시작| Spring
            MySQL -->|데이터 저장| Volume
        end
        Connector <-->|HTTP 루프백| Nginx
    end
```

운영에서는 Cloudflare Edge가 HTTPS와 WSS 연결을 받고, Mac mini의 cloudflared가 Nginx로 요청을 전달합니다. Nginx는 React 빌드 결과물을 제공하고 REST와 WebSocket 요청을 같은 호스트에서 Spring Boot로 전달합니다. [운영 Compose](compose.production.yaml) · [Nginx 설정](deploy/nginx.conf)

## 주요 기능

| 영역 | 기능 |
| --- | --- |
| Frontend | 첫 취임순으로 대통령 카드를 배치하고 마우스 휠과 키보드로 가로 탐색할 수 있습니다. 카드 회전·확대 효과와 지원 브라우저의 View Transition을 연결하고 상세에서 돌아올 때 위치와 초점을 복원합니다. |
| Frontend | 상세 화면은 프로필, 6개 분야의 레이더 차트, 흥망성쇠 기록, 주요 사건·발언과 가족·측근 기록을 제공합니다. 분야별 평가 근거 및 원문 출처로 이동할 수 있습니다. |
| Frontend | 현재 활성 방문자 수를 화면 하단에 표시합니다. 반응형 레이아웃, Lazy Loading, Skeleton Loading, 키보드 탐색과 화면 낭독기용 레이블을 적용했습니다. |
| Backend | 읽기 전용 REST API가 JdbcClient로 조회한 프로필과 사건 JSON을 JsonNode로 반환합니다. Flyway는 스키마와 초기 데이터를 관리합니다. |
| Backend | WebSocket은 브라우저 UUID별로 활성 연결을 집계합니다. 동일 UUID의 마지막 연결이 닫히거나 만료되면 집계에서 제외합니다. |
| Data Processing | 역사 자료와 공공 통계를 구조화해 사건, 출처, 사법 상태와 평가를 별도 필드로 관리합니다. Python으로 가중치 기반 점수를 계산하고 저장된 원본 행과 API 응답을 대조합니다. |

## 핵심 기술 설계

| 설계 | 적용 방식 |
| --- | --- |
| 페이지 전환과 요청 수명 | React Router loader의 `request.signal`을 fetch에 전달합니다. 상세 화면의 독립 사건 요청도 AbortSignal을 사용해 이동 중에 이전 응답이 남지 않도록 합니다. |
| 평가 자료의 일관성 | 상세 화면과 평가 근거 화면은 같은 대통령별 `/archive` 응답을 사용합니다. 서버는 프로필, 점수, 평가용 사건과 근거를 읽기 전용 트랜잭션에서 조회합니다. |
| 조회와 데이터 적재 | JdbcClient의 이름 있는 매개변수로 ID를 바인딩하고, Jackson JsonNode로 MySQL JSON 필드를 읽습니다. Flyway 버전 마이그레이션으로 스키마를 만들고, 검증한 JSON에서 생성한 반복 마이그레이션으로 자료를 적재합니다. |
| 실시간 접속 집계 | 브라우저 프로필의 localStorage에 저장한 UUID로 여러 탭을 한 방문자로 집계합니다. 서버는 소켓별 연결 상태를 추적하고 Ping/Pong과 만료 처리로 종료 통지가 없는 연결도 정리합니다. |
| 초기 로딩과 접근성 | 상세 라우트와 타임라인을 지연 로드하고 요청이 길어질 때 스켈레톤을 표시합니다. 화살표 키 탐색, 상세 화면 복귀 시 초점 복원, 차트의 텍스트 설명을 제공했습니다. |
| 평가 산식의 재현성 | Python은 사건 근거에 기록한 긍정·부정 가중치와 보정 상수를 사용해 0~10점을 계산합니다. 동일한 입력으로 산출물을 재생성하고 저장된 점수와 비교할 수 있습니다. |

## 운영 환경 및 보안

- **자체 운영 환경** — Mac mini M2 ARM64와 통합 메모리 16GB 환경에 Docker Compose 운영 구성을 구축했습니다. 개발과 운영의 Compose 구성과 DB 볼륨을 분리하고 Nginx만 루프백에 연결했습니다. Spring Boot와 MySQL은 Docker 네트워크로 통신합니다.
- **데이터베이스 최소 권한** — Flyway 마이그레이션 계정과 REST API 조회 계정을 분리했습니다. MySQL은 Docker Volume에 저장하고, 논리 백업을 격리 DB에 복원해 핵심 데이터와 마이그레이션 이력을 대조했습니다.
- **트래픽 제어** — Nginx에서 읽기 메서드만 허용하고 REST 요청률, WebSocket 연결 요청률과 동시 연결 수를 제한합니다. Spring Boot는 WebSocket의 Origin과 방문자 UUID를 검증합니다.
- **보안 점검** — CSP, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`를 설정했습니다. Git 이력과 컨테이너 이미지의 민감정보 노출을 검사하고, Trivy 결과를 바탕으로 Alpine 런타임 보안 패치와 MySQL Shell 제거를 적용했습니다.
- **복구** — Nginx, API, MySQL에 `unless-stopped` 정책을 설정했습니다. Docker Desktop 재시작 후 기존 볼륨을 사용해 API가 자동 복구되는 것을 확인했습니다.

## 테스트 및 성능 검증

| 검증 | 결과 |
| --- | --- |
| Java · Python | JUnit 12개, Python unittest 10개 통과 |
| WebSocket 통합 | 동일 UUID의 여러 탭이 한 명으로 집계되고 마지막 연결 종료 시 감소하는 시나리오 통과 |
| React Build · ESLint | TypeScript 검사, Vite 운영 빌드, ESLint 통과 |
| REST API 정합성 | 대통령 13명, 점수 78개, 평가용 사건 117건, 평가 근거 159개를 대조했습니다. 주요 사건 79건과 대통령 연결 89개, 가족·측근 관련 응답도 원본 입력과 비교했습니다. |
| DB 접근 권한 | 운영 조회 계정으로 대통령 목록 조회에 성공했고, 쓰기 요청은 MySQL에서 거부했습니다. |
| 백업 및 복원 | MySQL 백업을 격리 DB에 복원해 대통령 행과 Flyway 이력, 관련 사건의 행 수를 확인했습니다. |
| 웹 접근성 | Chrome 데스크톱·모바일에서 키보드로 카드 탐색과 상세 이동, 복귀 시 초점 복원을 확인했습니다. |
| Docker 운영 환경 | ARM64 이미지 빌드와 Compose 기동, Nginx 설정 검사, Docker Desktop 재시작 후 API 복구를 확인했습니다. |

Mac mini 내부 루프백의 운영 스택에서 측정했습니다. REST 지연 시간에는 응답 본문 수신 시간이 포함됩니다.

| 측정 항목 | 결과 |
| --- | ---: |
| Nginx·Spring Boot·MySQL 메모리 합계(표본) | 약 0.66 GiB |
| REST 순차 요청 | 20/20 성공 |
| REST 동시 작업 요청(작업자 4개, 목록·상세 혼합) | 96/96 성공 |
| 동시 작업 요청 p95 | 23.38 ms |
| Docker Desktop 재시작 후 API 복구 | 16.8초 |

라우트와 타임라인을 분리한 뒤 Vite 빌드 기준 첫 화면 JavaScript의 gzip 합계는 **113.84 kB에서 106.51 kB**로 줄었습니다.

## API 명세

### 서비스 API

| HTTP Method | Endpoint | Description |
| --- | --- | --- |
| GET | `/api/presidents` | 첫 취임순으로 정렬한 대통령 목록 |
| GET | `/api/presidents/{id}` | 대통령 한 명의 프로필 |
| GET | `/api/presidents/{id}/archive` | 프로필, 분야별 점수, 평가용 사건과 근거 |
| GET | `/api/presidents/{id}/events` | 대통령별 주요 사건과 발언 |
| GET | `/api/presidents/{id}/related-cases` | 대통령별 가족·측근 관련 사건 |
| GET (WebSocket Upgrade) | `/ws/presence?visitorId={uuid}` | 활성 방문자 수 수신 |

### 로컬 개발 및 컨테이너 상태 확인

| HTTP Method | Endpoint | Description |
| --- | --- | --- |
| GET | `/actuator/health` | 개발 백엔드와 운영 컨테이너 내부에서 사용하는 상태 확인 경로 |

## 프로젝트 구조

```text
president-api/
├── frontend/               React 화면과 WebSocket 클라이언트
├── backend/                Spring Boot API와 Flyway 마이그레이션
├── data/                   역사 데이터, 평가 산식, 정합성 검사
├── deploy/                 Nginx와 MySQL 운영 설정
├── docs/                   로컬 설계·검증 기록
├── capture/                로컬 실행 화면
├── compose.yaml            개발 환경
└── compose.production.yaml 운영 환경
```

## 로컬 실행

Docker Desktop을 실행한 뒤 소스를 내려받고 개발 환경 파일을 준비합니다.

```sh
git clone --branch JAVA https://github.com/ujo-orr/president-api.git
cd president-api
cp .env.example .env
```

Windows PowerShell에서는 복사 명령으로 `Copy-Item .env.example .env`를 사용합니다. `.env`의 `MYSQL_PASSWORD`와 `MYSQL_ROOT_PASSWORD`에 서로 다른 개발용 비밀번호를 입력한 뒤 실행합니다.

```sh
docker compose up -d --build --wait
```

[로컬 웹 화면](http://127.0.0.1:5173)에 접속합니다. 실행을 마치면 프로젝트 루트에서 `docker compose down`으로 컨테이너를 종료합니다.

## AI 활용

GPT와 Codex를 활용한 **AI-assisted Development** 프로젝트입니다. 기획과 요구사항 구체화, 역사 자료 조사와 구조화, 평가 기준 수립, 코드 작성과 리팩토링, 테스트 작성 및 검증, 기술 문서화에 활용했습니다.

서비스는 저장된 사건 근거와 가중치에 정해진 산식을 적용해 생성한 평가 결과를 제공합니다. AI는 개발과 평가 자료 작성에 활용하며, 서비스의 조회 요청은 저장된 자료를 반환합니다. 평가에는 제작자의 판단이 포함되므로 점수와 함께 원문, 가중치, 산식을 공개해 판단 과정을 확인할 수 있도록 했습니다.

> 해당 웹 페이지는 공공데이터를 최대한 활용하였으나, 점수를 매기는 과정에서 제작자의 주관이 들어갑니다.

## 개발 기록 및 자료 출처

[Development Blog](https://ujo-orr.tistory.com/category/FullStack%20Project/President%20API) · [GitHub Repository](https://github.com/ujo-orr/president-api/tree/JAVA) · [Live Service](https://www.ujoorr.site)

대통령 약력과 재임 기간은 대통령기록관을 참고했습니다. 사건·통계는 화면의 출처 링크와 단위를 확인할 수 있습니다. 초상별 파일 출처와 라이선스, 흑백·크롭 표시는 각 대통령 상세 화면에 기록했습니다. [대통령기록관](https://www.pa.go.kr/online_contents/president/history01.jsp) · [국가기록원](https://www.archives.go.kr/) · [평가 기준과 출처](https://www.ujoorr.site/evaluation-methods)

<details>
<summary>정당 심볼 출처 및 이용 조건</summary>

정당명을 식별하는 데 사용한 이미지의 원본과 이용 조건은 각 파일 페이지에서 확인할 수 있습니다. 자료 페이지에서 공개 도메인으로 표시한 심볼을 사용하며, 원본에 별도 상표 표시가 있는 경우 해당 안내도 함께 확인할 수 있습니다.

- [자유당](https://commons.wikimedia.org/wiki/File:%EC%9E%90%EC%9C%A0%EB%8B%B9_%EB%A1%9C%EA%B3%A0.svg#Licensing) · [민주당(1955)](https://commons.wikimedia.org/wiki/File:%EB%AF%BC%EC%A3%BC%EB%8B%B9%281955%EB%85%84%29_%EB%A1%9C%EA%B3%A0.svg#Licensing) · [민주공화당](https://commons.wikimedia.org/wiki/File:%EB%AF%BC%EC%A3%BC%EA%B3%B5%ED%99%94%EB%8B%B9_%EC%9B%8C%EB%93%9C%EB%A7%88%ED%81%AC.svg#Licensing) · [민주정의당](https://commons.wikimedia.org/wiki/File:Democratic_Justice_Party_emblem.svg#Licensing) · [민주자유당](https://commons.wikimedia.org/wiki/File:%EB%AF%BC%EC%A3%BC%EC%9E%90%EC%9C%A0%EB%8B%B9_%EC%8B%AC%EB%B3%BC.svg#Licensing) · [신한국당](https://commons.wikimedia.org/wiki/File:%EC%8B%A0%ED%95%9C%EA%B5%AD%EB%8B%B9_%EB%A1%9C%EA%B3%A0.svg#Licensing) · [새정치국민회의](https://commons.wikimedia.org/wiki/File:Logo_of_the_National_Congress_for_New_Politics_%28Sign_only%29.svg#Licensing)
- [새천년민주당](https://commons.wikimedia.org/wiki/File:Logo_of_Millennium_Democratic_Party.svg#Licensing) · [열린우리당](https://commons.wikimedia.org/wiki/File:Logo_of_the_Uri_Party_%28Sign_only%29.svg#Licensing) · [한나라당](https://commons.wikimedia.org/wiki/File:Logo_of_the_Grand_National_Party.svg#Licensing) · [새누리당](https://commons.wikimedia.org/wiki/File:Logo_of_the_Saenuri_Party.svg#Licensing) · [자유한국당](https://commons.wikimedia.org/wiki/File:Logo_of_the_Liberty_Korea_Party_%28Sign_only%29.svg#Licensing) · [더불어민주당](https://commons.wikimedia.org/wiki/File:Logo_of_the_Minjoo_Party_of_Korea_%28Sign_only%29.svg#Licensing) · [국민의힘](https://commons.wikimedia.org/wiki/File:Logo_of_People_Power_Party_of_Korea_%28Logo_only%29.svg#Licensing)

</details>
