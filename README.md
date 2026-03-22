# Book Commerce — 아키텍처 결정 기록

> 이 문서는 프로젝트의 주요 기술 결정과 그 이유를 기록합니다.
> "왜 이렇게 만들었나"에 대한 답변이며, 팀원 모두가 같은 맥락을 공유하기 위해 작성했습니다.

---

## 배경 — 모듈형 모노리식에서 MSA로

처음에는 [spring-multimodule](https://github.com/Hoya517/spring-multimodule) 방식으로 개발을 고려했습니다.

```
spring-multimodule/
├── module-common
├── module-member
├── module-order
├── module-payment
└── module-product
```

모듈형 모노리식은 코드 수준에서 도메인을 분리하지만, **빌드 및 배포 단위는 여전히 하나**입니다.
이 방식으로는 해결하기 어려운 문제가 있었습니다.

| 문제 | 설명 |
|---|---|
| 독립 배포 불가 | product 기능 수정 시 전체 서비스 재배포 필요 |
| 독립 스케일링 불가 | 상품 조회 트래픽이 몰려도 product만 늘릴 수 없음 |
| 장애 전파 | 결제 모듈 장애가 회원 조회에도 영향 |
| DB 공유 | 모든 모듈이 같은 DB를 쓰면 스키마 변경이 전체에 영향 |

**결론:** 서비스별 독립 배포·확장·장애 격리가 필요한 구조이므로 MSA로 전환합니다.

---

## 왜 Kubernetes가 아닌 Spring Cloud인가

MSA를 구성하는 방법은 크게 두 가지입니다.

### Kubernetes 방식
```
인프라가 서비스 디스커버리, 로드밸런싱, 라우팅을 처리
→ 개발자는 YAML(Deployment, Service, Ingress) 작성에 집중
```

### Spring Cloud 방식
```
코드가 서비스 디스커버리, 로드밸런싱, 라우팅을 처리
→ 개발자는 Java 코드로 MSA 패턴을 직접 구현
```

**Spring Cloud를 선택한 이유:**

**1. 학습 목적에 맞습니다.**
K8s는 "MSA를 어떻게 운영하는가"의 문제입니다. Spring Cloud는 "MSA가 코드 레벨에서 어떻게 동작하는가"를 이해하게 해줍니다. Eureka가 어떻게 서비스를 등록하고 찾는지, Gateway가 어떻게 라우팅하는지를 직접 다루는 것이 지금 단계에서 더 중요합니다.

**2. 인프라 복잡도를 줄입니다.**
K8s 클러스터 구성(Control Plane, Worker Node, CNI, Ingress Controller 등)은 7일 프로젝트에서 본질이 아닙니다. Spring Cloud는 `docker-compose up` 한 줄로 동일한 MSA 환경을 구성할 수 있습니다.

**3. Java 개발자에게 친숙합니다.**
K8s는 별도 학습 곡선이 있습니다. Spring Cloud는 기존 Spring Boot 지식 위에서 어노테이션 몇 개로 시작할 수 있습니다.

> **언제 K8s로 전환하는가:** 서비스 수가 많아지고, 자동 스케일링·무중단 배포·멀티 클러스터가 필요해지는 시점. 지금은 Spring Cloud로 MSA 패턴을 이해하는 것이 우선입니다.

---

## Spring Cloud 주요 구성 요소

MSA에서 서비스들이 서로를 어떻게 찾고, 외부 요청을 어떻게 처리하는지 두 컴포넌트가 핵심 역할을 합니다.

### Eureka Server — 서비스 레지스트리

각 서비스는 시작될 때 자신의 이름과 주소를 Eureka에 등록합니다.
다른 서비스를 호출할 때 IP를 하드코딩하지 않고 이름으로 찾습니다.

```
[order-service 시작] ──→ Eureka에 "나는 order-service, 19094포트" 등록
[payment-service]   ──→ "order-service 어디 있어?" 질의
                    ←── Eureka가 주소 응답 → 호출
```

서비스가 늘어나거나 IP가 바뀌어도 코드 변경 없이 동작합니다.
K8s의 Service 디스커버리와 동일한 개념을 코드 레벨에서 구현한 것입니다.

### API Gateway — 단일 진입점

모든 외부 요청이 Gateway를 통해서만 들어옵니다.

```
[클라이언트]
    │
    ▼
Gateway (19091)  ← JWT 검증, 라우팅
    ├── /auth/**      → member-service (19092)
    ├── /products/**  → product-service (19093)
    ├── /orders/**    → order-service (19094)
    └── /payments/**  → payment-service (19095)
```

Gateway가 하는 일:
- **JWT 토큰 검증** — 한 곳에서 처리, 각 서비스는 인증 로직 불필요
- **라우팅** — URL 패턴에 따라 적절한 서비스로 전달
- **헤더 변환** — `X-User-Id`, `X-Role` 헤더를 추가해 하위 서비스로 전달

K8s의 Ingress Controller와 동일한 역할을 합니다.

---

## 왜 헥사고날 아키텍처인가

전통적인 레이어드 아키텍처(Controller → Service → Repository)는 프로젝트가 커질수록 다음 문제가 생깁니다.

- 도메인 로직을 테스트하려면 Spring Context와 DB가 필요
- DB를 교체하거나 API 스펙이 바뀌면 Service까지 수정
- JPA 엔티티가 API 응답으로 직접 노출되면 보안 이슈 발생
- 비즈니스 로직과 기술 세부사항이 뒤섞여 추적이 어려워짐

### 헥사고날 아키텍처의 핵심

```
[외부 세계]                    [내부: 도메인]
  REST API  ──→  in port  ──→  비즈니스 로직
  Feign    ←──  out port ←──  (순수 Java)
  JPA      ←──  out port
```

**도메인은 아무것도 모릅니다.** JPA도, Spring도, REST도 모릅니다.
외부 세계(DB, API)가 도메인에 맞춰 어댑터를 구현합니다.

```java
// ✅ 순수 도메인 — 의존하는 것이 아무것도 없음
public class Member {
    private Long id;
    private String email;
    private String password;
    private MemberRole role;
}

// ✅ 아웃바운드 포트 — 도메인이 "무엇이 필요한지"만 정의
public interface MemberRepository {
    Optional<Member> findByEmail(String email);
    Member save(Member member);
}

// ✅ 어댑터 — 기술 세부사항은 infrastructure에만 존재
@Repository
public class MemberRepositoryAdapter implements MemberRepository {
    private final MemberJpaRepository jpaRepository; // JPA는 여기서만
}
```

**실질적인 이점:**

| 상황 | 레이어드 | 헥사고날 |
|---|---|---|
| 도메인 로직 단위 테스트 | Spring Context 필요 | 순수 Java, 빠름 |
| JPA → 다른 DB로 교체 | Service까지 수정 | Adapter만 교체 |
| API 스펙 변경 | DTO 없으면 도메인 수정 | DTO만 수정 |
| 보안 이슈 (password 노출) | 엔티티 반환 시 위험 | DTO 분리로 방지 |

---

## 기타 주요 설계 결정

### 서비스 경계 — 어디에 뭘 넣었는가

처음에 고민한 내용을 정리합니다.

**예치금(deposit)을 member-service에 넣은 이유**
payment-service에 두면 "잔액 조회"를 위해 항상 payment를 호출해야 합니다. 예치금은 회원의 상태(잔액)이므로 member가 소유하는 것이 자연스럽고, 서비스 간 호출을 하나 줄입니다.

**장바구니(cart)를 order-service에 넣은 이유**
장바구니는 결국 주문의 전 단계입니다. `cart → order` 전환이 같은 서비스 안에서 일어나면 트랜잭션 처리가 단순해집니다.

**정산(settlement)을 MVP 범위에서 제외한 이유**
월별 스케줄러 + 기간별 판매 집계 + 수수료 계산은 order, product, member 데이터를 모두 참조합니다. 7일 안에 완성하기보다 도메인 구조(포트 인터페이스)만 잡아두고, MVP 이후 구현하는 것이 현실적입니다.

### 서비스 간 통신 — 동기(Feign) 선택 이유

비동기(Kafka/RabbitMQ)는 eventual consistency, 메시지 스키마 관리, 브로커 운영 등 별도 복잡도가 있습니다. 7일 프로젝트에서는 Feign 기반 동기 호출로 시작합니다. 주요 호출:

```
order-service → product-service  (재고 차감)
order-service → member-service   (예치금 차감)
```

### JWT를 Gateway에서만 검증하는 이유

각 서비스가 JWT 검증 로직을 갖고 있으면 secret key를 모든 서비스에 관리해야 합니다. Gateway가 한 번 검증하고 `X-User-Id`, `X-Role` 헤더로 변환해 내려보내면, 하위 서비스는 헤더만 읽으면 됩니다.

---

## 빠른 시작

```bash
# 1. 환경 변수 설정
cp .env.example .env
# .env 파일의 JWT_SECRET_KEY에 아래 명령어 결과값 입력
openssl rand -base64 64

# 2. DB + Eureka 실행
docker-compose up -d postgres eureka-server

# 3. 서비스 기동 순서
# member(19092) → product(19093) + order(19094) → payment(19095) → gateway(19091)
cd member-service && ./gradlew bootRun
```

> 상세 세팅은 팀 노션 참고 (gradle.properties Java 경로 설정 포함)

---

## 팀 개발 분담

| 인원 | 담당 | 주요 구현 기능 |
|---|---|---|
| A | member-service | 판매자 등록, 예치금 충전/차감 |
| B | product-service + order-service | 상품 CRUD, 주문, 장바구니 |
| C | payment-service + 인프라 | 결제 처리, Gateway 유지보수 |
