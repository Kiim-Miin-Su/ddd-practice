# JPASHOP 모듈 작업 계약

## 2026-12-05 · 독립 서비스 모듈 구성

- 루트는 Gradle 집계·공통 설정만 담당한다. Java 21, Spring Boot 4.2.0, Spring Cloud 2026.0.0을 사용한다.
- `member-service`, `item-service`, `order-service`, `config-server`, `gateway-server`, `eureka-server`를 등록한다.
- 모든 모듈은 자체 실행 클래스·리소스·Gradle 의존성을 갖는다. 모듈 간 `project(...)` 의존성은 테스트를 포함해 금지한다.
- 공통 응답·예외 코드는 업무 서비스마다 소유한다. 공유 라이브러리 모듈이나 다른 서비스의 소스 디렉터리를 연결하지 않는다.
- 기존 회원·상품·주문 Java 코드의 동작과 패키지 선언은 보존한다. **도메인 간 참조 제거와 `@HttpExchange`는 사용자가 구현한다.**
- 서비스 간 통신은 Kubernetes를 기반으로 구성할 예정이다. 이번 작업에는 Kubernetes 리소스 생성·배포, HTTP 클라이언트, Eureka Client 등록을 포함하지 않는다.

## 모듈별 계약

| 모듈 | 기본 포트 | 구성 |
| --- | --- | --- |
| 회원 | 8081 | 회원 코드·PasswordConfig·로컬 common·별도 H2 DB·기존 회원 테스트 |
| 상품 | 8082 | 상품·카테고리 코드·로컬 common·별도 H2 DB |
| 주문 | 8083 | 주문·주문상품·배송 코드·로컬 common·별도 H2 DB |
| Config Server | 8888 | `@EnableConfigServer`, native 저장소, 공통 로그 설정 제공 |
| Gateway | 8080 | WebFlux, 세 업무 서비스 경로 전달, 환경변수로 대상 URI 변경 |
| Eureka Server | 8761 | `@EnableEurekaServer`, standalone, 자기 등록·레지스트리 조회 비활성화 |

Config Client는 업무 서비스와 Gateway에만 포함한다. `CONFIG_SERVER_URL`이 없으면 localhost를 사용하며 Config Server가 없어도 로컬 설정으로 시작하도록 `optional:`을 사용한다. Config Server는 서비스 이름·포트·DB를 공통 설정으로 배포하지 않는다.

Gateway의 `MEMBER_SERVICE_URL`, `ITEM_SERVICE_URL`, `ORDER_SERVICE_URL`은 로컬 주소를 기본으로 하며 Kubernetes에서는 해당 Service DNS·포트로 바꾼다. 경로를 제거하거나 재작성하지 않는다. `lb://` 기반 탐색은 구성하지 않는다.

기존 Spring Security 의존성과 회원 비밀번호 인코더를 보존한다. API 인증·CSRF 정책 변경은 이번 범위에 포함하지 않는다. 업무 DB 기본값은 개발용 인메모리 H2이며 외부 DB 마이그레이션은 실행하지 않는다.

## 사용자 후속 구현 목록

| 위치 | 현재 남아 있는 다른 서비스 참조 |
| --- | --- |
| `member-service/.../Member.java` | `Order`, `List<Order>` JPA 연관관계 |
| `item-service/.../Item.java` | `OrderItem`, `List<OrderItem>` JPA 연관관계 |
| `order-service/.../Order.java` | `Member`, 회원 양방향 연관관계·팩터리 인자 |
| `order-service/.../OrderItem.java` | `Item`, 상품가격·재고 차감·복원 호출 |
| `order-service/.../Delivery.java` | 회원 서비스의 `Address` |
| `order-service/.../OrderService.java` | 회원·상품 Repository, 엔티티·Address 조회와 조립 |
| `order-service/.../OrderInfo.java` | `Member`를 응답 데이터에 포함 |
| `order-service/.../CreateOrderResponse.java` | `OrderInfo.member()`를 통한 회원 엔티티 접근 |

위 참조가 남아 있는 동안 업무 모듈의 컴파일·테스트·실행과 루트 전체 빌드는 완료 상태가 아니다. 모듈 의존성 추가나 코드 제외로 오류를 숨기지 않는다. HTTP 계약, 주문 응답 DTO, 재고 처리와 서비스별 트랜잭션·실패 복구는 실제 통신 구현 시 함께 결정한다.

## 검증과 문서 대조

- `README.md`: 모듈 구조, 포트, 실행 명령, 설정 변수, 보존된 기존 API와 미완료 참조를 함께 기록한다.
- `PROMPT.md`: 이 파일을 현재 범위와 사용자 후속 구현의 기준으로 사용한다.
- Figma: 저장소 및 기존 포트폴리오 기록에 연결된 파일·노드가 없다. 동기화 완료로 기록하지 않는다.
- `portfolio_builder/INFO.md`: 이번 구조 변경과 실제 검증 결과를 이전 단일 프로젝트 이력과 구분하여 추가한다.
- 검증 범위: 모듈 등록·의존성 차단, 새 서버별 설정 테스트·Boot JAR, 업무 모듈 컴파일 실패 원인, 기존 Java 소스 보존과 최종 diff.
- 실제 서비스 간 요청, Kubernetes 배포, 외부 DB, 업무 API의 런타임 검증은 후속 구현 범위다.
