# 회원·상품·주문 API를 DDD 4계층으로 읽기

이 문서는 2026-12-06 기준 6개 Gradle 모듈의 구성과 회원·상품·주문 API의 4계층 학습 코드를 설명한다. 모듈별 빌드·실행 설정과 Eureka 기반 서비스 탐색을 구성했으며, `OrderService` 등의 도메인 간 Java 참조는 사용자 후속 구현을 위해 그대로 두었다.

## 모듈 구성과 현재 작업 범위

루트는 Java 소스를 갖지 않는 Gradle 집계 프로젝트다. 각 모듈은 자체 실행 클래스와 `build.gradle.kts`를 갖고 별도 Boot JAR를 생성하도록 설정했다. **모듈 간 Gradle `project(...)` 의존성은 모든 구성에서 금지**한다. 공통 응답·예외 클래스는 회원·상품·주문 서비스에 각각 포함한다.

| 모듈 | 기본 포트 | 역할 |
| --- | --- | --- |
| `member-service` | 8081 | 회원 코드, 비밀번호 인코더, 회원 전용 DB |
| `item-service` | 8082 | 상품·카테고리 코드, 상품 전용 DB |
| `order-service` | 8083 | 주문·주문상품·배송 코드, 주문 전용 DB |
| `gateway-server` | 8080 | `/member/**`, `/item/**`, `/order/**`와 각 기본 경로 전달 |
| `config-server` | 8888 | native 방식으로 `classpath:/config-repo/`의 설정 제공 |
| `eureka-server` | 8761 | standalone Eureka Server |

**현재는 구조 분리 단계다.** 2026-12-05 모듈 분리 당시 기존 회원·상품·주문 Java 소스 50개는 내용을 변경하지 않았다. 2026-12-06 주문 소스 경로를 패키지 구조에 맞추고 사용하지 않는 import를 제거했다. `Member → Order`, `Item → OrderItem`, 주문 코드의 회원·상품 참조가 남아 있어 업무 모듈 컴파일과 루트 전체 `build`는 완료 상태가 아니다. 이 참조 제거와 Kubernetes 기반 `@HttpExchange` 구현은 사용자가 진행한다. 다른 모듈을 의존성으로 추가해 컴파일을 우회하지 않는다. 기존 API 설명은 보존된 코드 계약이며 현재 실행 성공을 뜻하지 않는다.

[작업 계약과 후속 참조 목록](PROMPT.md)에 범위를 기록했다. 기존 `jpabook.jpashop.*` 패키지 선언은 유지하며, 회원·상품은 `src/main/java/member`, `src/main/java/item`에 있다. 주문은 `order-service/src/main/java/jpabook/jpashop/order`로 경로를 정리했다. 주문의 공통 응답·예외도 해당 모듈의 `src/main/java/jpabook/jpashop/common`에 둔다.

### 빌드와 실행

Java 21, 기존 Gradle Wrapper 9.9.2, Spring Boot 4.2.0을 유지한다. Spring Cloud는 [공식 호환 버전](https://docs.spring.io/spring-cloud-release/reference/)인 2026.0.0 BOM으로 관리한다. 각 모듈의 의존성은 해당 `build.gradle.kts`에 선언하고 Java 버전·테스트 설정·플러그인 버전은 루트에서 관리한다.

```bash
# 모듈 목록과 Gradle 의존성 제한 검사
./gradlew projects verifyModuleIsolation

# 새 서버 3개만 테스트하고 실행 JAR 생성
./gradlew :config-server:test :config-server:bootJar :gateway-server:test :gateway-server:bootJar :eureka-server:test :eureka-server:bootJar

# 각 명령은 별도 터미널에서 실행
./gradlew :config-server:bootRun
./gradlew :gateway-server:bootRun
./gradlew :eureka-server:bootRun

# 아래 업무 모듈 실행은 도메인 참조 정리 후 가능
./gradlew :member-service:bootRun
./gradlew :item-service:bootRun
./gradlew :order-service:bootRun

# 전체 모듈 빌드·테스트 (현재는 기존 참조로 실패)
./gradlew build
```

최초 빌드에는 Maven 의존성 다운로드가 필요할 수 있다. `--offline`은 필요한 의존성이 모두 캐시된 뒤 사용한다. 루트에 통합 실행 애플리케이션은 없다.

### 2026-12-05 모듈 분리 당시의 실행 검증

2026-12-05 다음 결과를 확인했다.

| 검증 | 결과 |
| --- | --- |
| `./gradlew projects verifyModuleIsolation --offline` | 6개 모듈 등록·프로젝트 의존성 없음 확인 |
| Config Server `test`, `bootJar` | 테스트 1개 통과·실행 JAR 생성. native 저장소에서 공통 로그 설정 조회 확인 |
| Gateway `test`, `bootJar` | 테스트 1개 통과·실행 JAR 생성. 세 라우트의 URI·Path 설정 확인 |
| Eureka Server `test`, `bootJar` | 테스트 1개 통과·실행 JAR 생성. 임의 포트에서 서버 기동과 standalone 설정 확인 |
| 임시 init script로 `member-service`의 `testImplementation`에 `project(":item-service")` 주입 | `Project dependencies are forbidden` 오류로 설정 단계에서 차단됨. 저장소 빌드 파일에는 금지 의존성을 추가하지 않음 |
| 세 업무 모듈 `compileJava --continue --offline` | 회원 3개·상품 3개·주문 24개 컴파일 오류. 보존된 다른 서비스 타입 참조에서 발생 |
| 기존 업무 Java 소스 대조 | 50개 파일 내용 동일. 회원은 기존 staging, 상품·주문은 작업 전 HEAD와 비교 |
| `git diff --check`, 문서 내 로컬 링크 검사 | 통과 |

Config Server는 오프라인으로 검증했고, Gateway의 캐시되지 않은 Spring Cloud 의존성을 내려받은 뒤 Gateway·Eureka 검증을 완료했다. 업무 테스트와 API 요청, Gateway의 실제 서비스 프록시, Kubernetes 배포는 검증하지 않았다. 새 서버 설정 테스트는 실제 업무 서비스 간 통신 성공의 근거가 아니다.

### 설정과 Kubernetes 연결 지점

회원·상품·주문과 Gateway는 `CONFIG_SERVER_URL`(기본 `http://localhost:8888`)로 Config Server에 접근한다. `optional:configserver:`를 사용하므로 서버가 없어도 각 모듈의 로컬 설정을 사용한다. 중앙 설정에는 공통 로그 형식만 두고 서비스 이름·DB·포트를 덮어쓰지 않는다. 파일 시스템이나 ConfigMap 마운트를 사용하려면 Config Server의 `CONFIG_SEARCH_LOCATIONS`를 `file:/config-repo/`처럼 지정한다. 설정 조회 경로는 `GET http://localhost:8888/member-service/default`다. [Config Server 공식 설명](https://docs.spring.io/spring-cloud-config/reference/server/environment-repository/file-system-backend.html)

Gateway는 원래 요청 경로를 유지하며 `lb://member-service`, `lb://item-service`, `lb://order-service`로 목적지를 찾는다. 이전 고정 주소용 `MEMBER_SERVICE_URL`, `ITEM_SERVICE_URL`, `ORDER_SERVICE_URL`은 현재 라우트에서 사용하지 않는다. Config·Eureka 서버 주소는 다음 환경변수로 지정한다. Kubernetes 예시는 해당 Service가 같은 namespace에 있고 같은 포트를 노출할 때의 값이며 실제 배포를 뜻하지 않는다.

| 환경변수 | 로컬 기본값 | Kubernetes 설정 예시 |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | `http://config-server:8888` |
| `EUREKA_SERVER_URL` | `http://localhost:8761/eureka/` | `http://eureka-server:8761/eureka/` |

Gateway는 [WebFlux 전용 설정 경로](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/configuration.html)를 사용한다. 업무 서비스·Gateway에 Eureka Client 의존성과 등록·조회 설정을 추가했다. 설정 테스트는 통과했지만 업무 서비스의 실제 Eureka 등록과 Gateway 프록시 요청은 아직 검증하지 않았다. 서비스 간 HTTP 호출, Kubernetes 매니페스트와 배포도 후속 범위다.

업무 서비스의 기본 DB는 `jpashop-member`, `jpashop-item`, `jpashop-order`라는 별도 인메모리 H2 DB다. 데이터는 JVM 종료 시 사라진다. 각 프로세스에서 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JPA_DDL_AUTO`, `SERVER_PORT`를 지정할 수 있다. 기본 스키마 설정은 로컬 학습용 `update`이며 외부 DB 사용 시 스키마 정책과 JDBC 드라이버를 별도로 구성한다. 기존 Spring Security starter와 `PasswordConfig`를 보존했으므로 인증·CSRF 정책은 기존 기본 동작을 따른다.


## 1. 요청과 응답

| 항목 | 현재 구현 |
| --- | --- |
| HTTP 메서드와 경로 | `POST /member/signup` |
| 요청 형식 | `Content-Type: application/json`, JSON 본문 |
| 성공 응답 | `201 Created`, JSON 본문 |
| 서버 포트 | Gateway `8080`, 회원 서비스 직접 접근 `8081` ([회원 설정](member-service/src/main/resources/application.yml)) |

요청 본문은 [SignupRequest](member-service/src/main/java/member/presentation/dto/SignupRequest.java)의 필드처럼 주소를 별도 객체로 감싸지 않는다.

```json
{
  "username": "memberA",
  "password": "example-password",
  "email": "memberA@example.com",
  "city": "Seoul",
  "street": "Wangsimli",
  "zipcode": "12345"
}
```

`username`, `password`, `email`에는 `@NotBlank`가, `email`에는 `@Email`이 선언되어 있다. [MemberController.signup()](member-service/src/main/java/member/presentation/MemberController.java)은 `@Valid`로 요청 DTO의 검증을 실행한다. 주소 필드에는 별도 검증 어노테이션이 없다. 비밀번호는 [PasswordConfig](member-service/src/main/java/jpabook/jpashop/config/PasswordConfig.java)의 `BCryptPasswordEncoder`로 인코딩한 뒤 회원 엔티티에 저장한다.

비밀번호에는 `@Length(min = 4)`도 선언되어 있어 최소 4글자인지 검사한다. 기존 수치 검증 어노테이션 `@Min`은 제거했다.

성공하면 컨트롤러가 [SignupResponse](member-service/src/main/java/member/presentation/dto/SignupResponse.java)를 [ApiResponse](member-service/src/main/java/jpabook/jpashop/common/response/ApiResponse.java)의 `data`에 담아 반환한다. 응답에는 회원 ID가 포함되고 비밀번호는 포함되지 않는다. 아래 `id`는 예시이며 실제 값은 저장 시 생성된다. `ApiResponse`의 값이 `null`인 필드는 JSON에서 제외된다.

```json
{
  "success": true,
  "data": {
    "id": 1,
    "username": "memberA",
    "email": "memberA@example.com",
    "memberAddressResponse": {
      "city": "Seoul",
      "street": "Wangsimli",
      "zipcode": "12345"
    }
  }
}
```

회원 이름이나 이메일이 이미 존재하면 [MemberService](member-service/src/main/java/member/application/MemberService.java)가 회원별 예외를 던진다. [MemberExceptionHandler](member-service/src/main/java/member/domain/exception/MemberExceptionHandler.java)는 해당 예외의 오류 코드와 메시지를 사용해 `409 Conflict`와 `ApiResponse.fail(...)`을 반환한다. 예를 들어 `memberA`라는 회원 이름이 중복되면 다음 형태다.

```json
{
  "success": false,
  "message": "중복된 아이디의 회원이 존재합니다.: memberA"
}
```

`IllegalArgumentException`은 `400 Bad Request`로 처리한다. 그 밖의 예외를 처리하는 공통 핸들러와 요청 DTO 검증 실패를 따로 처리하는 핸들러는 현재 없다.

다음은 요청 형식의 예시다.

```bash
curl -i -X POST http://localhost:8080/member/signup \
  -H 'Content-Type: application/json' \
  -d '{"username":"memberA","password":"example-password","email":"memberA@example.com","city":"Seoul","street":"Wangsimli","zipcode":"12345"}'
```

## 2. DDD 4계층에 대응한 코드

| 계층 | 현재 파일 | 이 요청에서 하는 일 |
| --- | --- | --- |
| 표현 계층 (Presentation) | [MemberController](member-service/src/main/java/member/presentation/MemberController.java), [SignupRequest](member-service/src/main/java/member/presentation/dto/SignupRequest.java), [SignupResponse](member-service/src/main/java/member/presentation/dto/SignupResponse.java), [MemberAddressResponse](member-service/src/main/java/member/presentation/dto/MemberAddressResponse.java) | HTTP 요청을 응용 계층 명령으로 바꾸고 결과를 HTTP 응답으로 변환 |
| 응용 계층 (Application) | [MemberService](member-service/src/main/java/member/application/MemberService.java), [SignupCommand](member-service/src/main/java/member/application/dto/SignupCommand.java), [MemberView](member-service/src/main/java/member/application/dto/MemberView.java) | 중복 확인, 비밀번호 인코딩, 회원 저장을 조정하고 결과 DTO 반환 |
| 도메인 계층 (Domain) | [Member](member-service/src/main/java/member/domain/Member.java), [Address](member-service/src/main/java/member/domain/vo/Address.java), [MemberRepository](member-service/src/main/java/member/domain/MemberRepository.java), [회원 예외](member-service/src/main/java/member/domain/exception) | 회원·주소와 저장소 계약, 회원 오류 코드 표현 |
| 인프라 계층 (Infrastructure) | [MemberRepositoryImpl](member-service/src/main/java/member/infra/MemberRepositoryImpl.java), [MemberJpaRepository](member-service/src/main/java/member/infra/MemberJpaRepository.java) | 도메인 저장소 계약을 Spring Data JPA로 구현 |

```mermaid
flowchart LR
    Client[HTTP 클라이언트] --> Controller[MemberController]
    Controller --> Command[SignupCommand]
    Command --> Service[MemberService]
    Service --> Domain[Member · Address]
    Service --> Port[MemberRepository]
    Port -. 구현 .-> Adapter[MemberRepositoryImpl]
    Adapter --> Jpa[MemberJpaRepository]
    Jpa --> DB[(H2 DB)]
    Service --> View[MemberView]
    View --> Controller
    Controller --> Response[SignupResponse · ApiResponse]
    Response --> Client
```

## 3. 실제 내부 처리 순서

1. `MemberController.signup()`은 JSON을 `SignupRequest`로 받고 `@Valid`를 실행한 뒤 `toCommand()`로 `SignupCommand`를 만든다.
2. `MemberService.signup()`은 `MemberRepository.existsByUsername()`과 `existsByEmail()`로 중복을 확인한다. 중복이면 각각 `DuplicatedUsername` 또는 `DuplicatedEmail`을 던진다.
3. 서비스는 `PasswordEncoder.encode()`로 비밀번호를 인코딩한다. `SignupCommand.toEntity(passwordHash)`가 `Address`와 `Member`를 만든다.
4. 서비스는 `MemberRepository.register(member)`를 호출한다. `MemberRepositoryImpl`은 `MemberJpaRepository.save(member)`에 위임한다.
5. 서비스는 저장된 `Member`를 `MemberView`로 변환해 반환한다. `MemberView`에는 `Address` 객체 대신 `city`, `street`, `zipcode` 문자열을 담는다. 이 메서드에는 `@Transactional`이 선언되어 있으며 저장 후 `findById()`로 다시 조회하지 않는다.
6. 컨트롤러는 `MemberView`를 `SignupResponse`로 변환하고 `ApiResponse.ok(signupResponse)`를 `201 Created`로 반환한다.

## 4. 검증 범위와 실행 환경

```bash
./gradlew test --offline
```

2026-12-05 **모듈 분리 전** 실행에서는 `compileJava`와 `compileTestJava`가 통과했지만 테스트 5개 모두 JDBC 드라이버를 찾지 못해 실패했다. 모듈 분리 작업에서 H2 런타임 의존성과 서비스별 인메모리 DB 설정을 추가했다. 현재 업무 모듈은 도메인 간 Java 참조가 남아 컴파일 단계에서 중단되므로 기존 테스트의 통과 여부는 참조 정리 후 다시 확인해야 한다.

2026-11-30에는 테스트 5개가 통과한 이력이 있다. [MemberRepositoryTest](member-service/src/test/java/jpabook/jpashop/member/MemberRepositoryTest.java)의 회원 가입·사용자명 중복·이메일 중복·이름 변경 4개와 [JpashopApplicationTests](member-service/src/test/java/jpabook/jpashop/JpashopApplicationTests.java)의 컨텍스트 로딩 1개다. 회원 가입 테스트는 `MemberView.city()`와 비밀번호 인코딩 결과를 확인한다. 이 테스트들은 서비스를 직접 호출하므로 컨트롤러의 `@Valid`와 비밀번호 `@Length(min = 4)` 동작을 검증하지 않는다. 이전 통과 결과를 현재 설정의 통과 근거로 사용하지 않는다.

프로젝트 실행 클래스패스의 Hibernate Validator로 `SignupRequest`를 별도 검사했다. 영문·숫자 각각 3글자는 실패하고 4글자는 통과했으며, 공백 4글자는 `@NotBlank`로 실패했다. 총 5가지 입력을 확인한 일회성 검사로, 저장소의 자동 회귀 테스트나 HTTP 요청 테스트에 포함되지는 않는다.

[회원 테스트 설정](member-service/src/test/resources/application.yml)은 `jdbc:h2:mem:jpashop-member-test`와 `ddl-auto: create-drop`을 사용한다. 테스트에서는 Config Client를 비활성화해 외부 서버가 필요하지 않다.

2026-12-05 별도 임시 Java 검사에서는 요청→Command 변환, 전량 주문을 포함한 재고 차감, 주문·배송 초기 상태, 양방향 참조, 가격·총액, 취소 시 재고 복원, 중복 취소·재고 부족·0/음수 주문 수량·배송 완료 후 취소 거부와 거부 시 상태 보존 등 12개 검사를 통과했다. 프로젝트 실행 클래스패스로 도메인 객체를 직접 호출한 일회성 검사이며, 저장소의 회귀 테스트에 추가하지 않았다.

주문 서비스의 DB 저장·롤백, cascade에 의한 INSERT, HTTP 요청 검증과 응답 직렬화는 이번에 실행하지 않았다. [회원 메인 DB 설정](member-service/src/main/resources/application.yml)은 서비스 전용 H2 인메모리 DB를 기본으로 사용한다. 상품·주문도 서로 다른 DB 이름을 사용한다.

## 5. 회원·상품 목록 조회의 4계층 흐름

| API | 응용 계층 반환값 | 표현 계층 응답 | 구현 범위 |
| --- | --- | --- | --- |
| `POST /member/signup` | `MemberView` | `201`, `ApiResponse<SignupResponse>` | 중복 확인·비밀번호 인코딩·저장 |
| `GET /member/all` | `List<MemberView>` | `200`, `ApiResponse<List<SignupResponse>>` | 전체 회원 조회, 기존 회원 응답 DTO 재사용 |
| `GET /item` | `List<ItemView>` | `200`, `ApiResponse<List<ItemResponse>>` | 전체 상품 조회 |

두 목록 조회에는 페이징·정렬 조건이 없다. 상품 생성은 `CreateItemRequest → CreateItemCommand → Item.create()` 변환까지만 작성했으며, 생성용 HTTP 엔드포인트와 응용 서비스 메서드는 아직 없다.

| 계층 | 회원 목록 | 상품 목록 | 학습 내용 |
| --- | --- | --- | --- |
| 표현 | [MemberController.findAll()](member-service/src/main/java/member/presentation/MemberController.java) | [ItemController.findAll()](item-service/src/main/java/item/presentation/ItemController.java) | 응용 DTO를 응답 DTO로 바꾸고 HTTP 상태와 `ApiResponse` 구성 |
| 응용 | [MemberService.findAll()](member-service/src/main/java/member/application/MemberService.java) | [ItemService.findAll()](item-service/src/main/java/item/application/ItemService.java) | `@Transactional(readOnly = true)` 안에서 조회 후 View로 변환 |
| 도메인 | [MemberRepository.findAll()](member-service/src/main/java/member/domain/MemberRepository.java) | [ItemRepository](item-service/src/main/java/item/domain/ItemRepository.java) | 응용 서비스가 사용할 저장소 인터페이스 정의 |
| 인프라 | [MemberRepositoryImpl](member-service/src/main/java/member/infra/MemberRepositoryImpl.java) | [ItemRepositoryImpl](item-service/src/main/java/item/infra/ItemRepositoryImpl.java), [ItemJpaRepository](item-service/src/main/java/item/infra/ItemJpaRepository.java) | 도메인 저장소 인터페이스를 구현하고 회원 목록은 Spring Data JPA, 상품 목록은 EntityManager의 JPQL로 조회 |

호출은 `Controller → Service → Repository 구현체`로 이어진다. 회원 조회는 `JpaRepository`, 상품 목록 조회는 `EntityManager.createQuery("select i from Item i", Item.class)`를 사용한다. 소스 의존성에서는 서비스가 도메인의 저장소 인터페이스를 사용하고, 인프라 구현체가 그 인터페이스를 구현한다. `MemberRepositoryImpl`에 남긴 JPQL 코드는 주석이며 실제 조회는 Spring Data JPA에 위임한다.

회원 응답은 `MemberView`에서 주소 문자열을 받아 `MemberAddressResponse.of(...)`로 묶는다. 따라서 표현 계층의 주소 응답 DTO는 도메인 `Address`를 직접 참조하지 않는다. 상품의 `ItemView`·`ItemResponse`와 생성 DTO는 아직 `List<Category>` 엔티티를 직접 담는다. 회원과 같은 수준의 DTO 분리가 끝난 상태는 아니다.

### 회원 이름 변경과 변경 감지

`MemberService.updateMemberUsername(memberId, username)`은 트랜잭션 안에서 이름 중복을 확인하고 회원을 조회한 뒤 `Member.changeUsername(username)`을 호출한다. 별도 `save()` 호출 없이 관리 중인 엔티티의 변경을 트랜잭션 종료 시 반영하는 학습 코드다. 현재 도메인 메서드의 이름 길이 검사는 주석 처리되어 있다.

`MemberService.findUser(memberId)`는 회원을 조회해 ID가 포함된 `MemberView`로 반환한다. 회원이 없으면 `IllegalArgumentException`을 던진다. 이름 변경과 단건 조회는 응용 서비스에만 있으며, 대응하는 컨트롤러 엔드포인트는 아직 없다.

`회원가입_유저이름_변경()` 테스트는 테스트 메서드 전체를 하나의 트랜잭션으로 묶지 않는다. 가입 후 이름을 `kiim`에서 `minsu`로 바꾸고, 서비스의 별도 조회와 저장소의 `existsByUsername("minsu")`로 변경이 반영됐는지 확인한다. 이름 변경 시 중복·없는 ID에 대한 실패 경로는 이 테스트에서 검증하지 않는다.

## 6. 도메인 객체의 상태와 연관관계

| 객체 | 변경한 메서드·설정 | 현재 역할 |
| --- | --- | --- |
| [Item](item-service/src/main/java/item/domain/Item.java) | `create()`, `increaseQuantity()`, `decreaseQuantity()` | 추상 클래스를 구체 클래스로 바꾸고 전체 setter를 제거해 생성과 재고 변경을 메서드로 표현 |
| [NotEnoughStockException](item-service/src/main/java/item/domain/exception/NotEnoughStockException.java) | `RuntimeException` 상속 | 재고 감소 조건을 만족하지 못하면 던지는 도메인 예외 |
| [Order](order-service/src/main/java/jpabook/jpashop/order/domain/Order.java) | `create()`, `cancle()`, `getTotalPrice()`, 연관관계 메서드 | 회원·배송·주문상품 연결, 주문일시 설정, 취소 및 총액 계산 |
| [OrderItem](order-service/src/main/java/jpabook/jpashop/order/domain/OrderItem.java) | `create()`, `cancel()`, `getTotalPrice()` | 수량·재고 검사, 주문가격 기록, 재고 차감·복원과 항목 금액 계산 |
| [Delivery](order-service/src/main/java/jpabook/jpashop/order/domain/Delivery.java) | `status = READY` | 새 배송의 초기 상태 설정 |
| `Order.orderItems`, `Order.delivery` | `cascade = ALL`, 배송 `LAZY` | 주문에서 주문 항목·배송으로 영속성 작업 전파, 배송 지연 조회 지정 |
| [Category](item-service/src/main/java/item/domain/Category.java) | `addChildCategory()`, 상품·부모 `LAZY` | 자식 목록과 부모 참조를 함께 설정하고 지연 조회 지정 |

`cascade = ALL`에는 삭제 전파도 포함된다. 주문 생성 서비스와 `POST /order`는 작성했으며, 취소는 도메인 메서드 `Order.cancle()`까지만 있다. 취소 서비스와 HTTP API는 아직 없다.

### 주문 생성 계약과 남아 있는 도메인 참조

`POST /order`는 다음 JSON을 받는다. `memberId`는 필수이며, `orderLines`는 비어 있으면 안 된다. 각 항목은 필수 상품 ID와 양수 수량을 받고, 배송지의 세 문자열에는 `@NotBlank`가 적용된다. 목록 원소와 배송 객체의 내부 필드는 `@Valid`로 검증하도록 선언했다.

```json
{
  "memberId": 1,
  "orderLines": [
    { "itemId": 10, "quantity": 2 },
    { "itemId": 20, "quantity": 1 }
  ],
  "delivery": {
    "city": "Seoul",
    "street": "Example Street",
    "zipcode": "12345"
  }
}
```

| 계층 | 코드 | 처리 |
| --- | --- | --- |
| 표현 | [OrderController](order-service/src/main/java/jpabook/jpashop/order/presentation/OrderController.java), [CreateOrderRequest](order-service/src/main/java/jpabook/jpashop/order/presentation/dto/CreateOrderRequest.java), `CreateOrderLine`, `DeliverRequest` | 요청 검증과 Command 변환, `201` 응답 구성 |
| 응용 | [OrderService](order-service/src/main/java/jpabook/jpashop/order/application/OrderService.java), `CreateOrderCommand`, `OrderCommandLine`, `DeliveryCommand`, `OrderInfo` | 트랜잭션 안에서 회원·상품 조회, 주소·배송 생성, 주문상품·주문 생성 호출과 저장 |
| 도메인 | `Order`, `OrderItem`, `Delivery`, [OrderRepository](order-service/src/main/java/jpabook/jpashop/order/domain/OrderRepository.java), `Item.decreaseQuantity()` | 주문 생성·취소 규칙, 재고 변경, 주문 저장 계약 |
| 인프라 | [OrderRepositoryImpl](order-service/src/main/java/jpabook/jpashop/order/infrastructure/OrderRepositoryImpl.java), `OrderJpaRepository` | `OrderRepository.save()`를 Spring Data JPA에 위임 |

`CreateOrderRequest.orderLines`는 `List<OrderCommandLine>`으로, `DeliverRequest`는 `DeliveryCommand`로 변환된다. 서비스는 상품 ID로 조회한 `Item`과 수량을 `OrderItem.create()`에 넘긴다. 이 팩터리는 상품가격을 주문가격으로 기록하고 재고를 차감한다. `Order.create()`에는 `orderItems.toArray(OrderItem[]::new)`로 변환한 배열을 전달한다. 현재 팩터리가 `OrderItem...` 가변 인자를 받기 때문이다.

주문일시는 `Order.create()`에서, 초기 주문·배송 상태는 엔티티 필드에서 설정한다. 생성 요청에 가격·상태·주문일시를 받지 않는다. 배송과 주문상품은 주문에 연결하고 `OrderRepository.save(order)`로 함께 저장하도록 구성했다.

현재 컨트롤러 반환 타입은 `ApiResponse<OrderInfo>`다. `OrderInfo`가 `Member`, `List<OrderItem>`, `Delivery` 엔티티를 직접 포함한다. `Member`의 비밀번호 필드와 양방향 참조가 응답에 노출될 수 있고 순환 직렬화 문제가 있어 응답 계약 정리가 필요하다. 작성된 `CreateOrderResponse`는 아직 컨트롤러에서 사용하지 않으며 이 DTO 역시 일부 엔티티를 포함한다. 정상 JSON 응답을 HTTP로 확인한 상태는 아니다.

Gradle 모듈 분리는 완료했으며, 주문 소스는 패키지 구조에 맞게 경로를 정리했다. `OrderCommandLine`의 사용하지 않는 표현 DTO import는 제거했다. 주문 서비스의 회원·상품 Repository 사용, 도메인 간 엔티티 연관관계와 엔티티를 포함한 응답 구조는 남아 있다. 도메인 간 참조 제거와 Kubernetes 기반 `@HttpExchange` 통신은 사용자가 후속 구현한다.

## 7. 미완료 항목과 문서 대조

이전 재고 예외의 메시지 누락은 `13bca3c`에서 문자열 생성자에 `super(message)`를 추가해 수정됐다. 이번 변경에서는 전량 주문을 허용하고 주문상품 생성 시 재고를 차감하도록 연결했다. 아래 항목은 Java 코드에 남아 있는 제한사항이다.

- `Item.decreaseQuantity()`를 직접 호출하면 0/음수 수량을 거부하지 않는다. 주문상품 생성 경로는 `OrderItem.create()`에서 양수 검사를 먼저 수행한다.
- 주소가 `null`인 `Member`를 `MemberView.from()`에 전달하면 `NullPointerException`이 발생한다. 현재 회원 테스트는 주소가 있는 경우만 다룬다.
- 회원 이름 변경의 길이 제한은 현재 비활성화되어 있다.
- 상품 응답의 `Category` 엔티티와 양방향 연관관계를 HTTP로 직렬화하는 동작은 확인하지 않았다.
- 주문 응답 DTO 정리, 주문 전용 회귀 테스트, DB·HTTP 검증, 도메인 간 참조 제거와 `@HttpExchange` 연결은 후속 구현 범위다.

| 문서화 대상 | 2026-12-05 대조 결과 |
| --- | --- |
| README | 6개 모듈의 역할·포트·빌드·실행 방법과 기존 도메인 참조의 후속 구현 범위를 반영 |
| `PROMPT.md` | 이번 모듈 구조·제약·사용자 후속 구현 계약을 신규 작성 |
| Figma | 저장소와 기존 프로젝트 기록에 연결된 파일·노드 정보 없음 |
| 포트폴리오 자료 | `portfolio_builder/INFO.md`의 이전 이력과 대조. 이번 모듈 구성·검증 결과를 별도 항목으로 갱신 |

이 기록은 학습 코드와 로컬 검증을 설명한다. 원격 반영 여부는 해당 Git 커밋·브랜치로 확인하며, 주문 API의 HTTP 검증이나 운영 배포 완료를 뜻하지 않는다.

## 8. Eureka Client 등록과 `lb://` 라우팅

2026-12-06 학습 설명과 적용 내용을 기록한다. 필요한 구성은 **Eureka Client 의존성 추가 → Eureka 접속 설정 → Gateway의 목적지를 `lb://서비스명`으로 변경**하는 순서다.

| 구성요소 | 담당하는 일 | 예시 |
| --- | --- | --- |
| Config Server | 서비스에 필요한 설정 제공 | 공통 로그 형식 제공 |
| Eureka Server | 서비스 이름과 실행 주소 목록 관리 | `order-service`의 인스턴스 주소 목록 제공 |
| Gateway | 들어온 요청을 해당 서비스로 전달 | `/order/**` 요청을 주문 서비스로 전달 |
| Spring Cloud LoadBalancer | 서비스 인스턴스 중 요청할 대상 선택 | 조회한 주문 서비스 주소 중 하나 선택 |

### 8-1. Gateway와 업무 서비스에 Eureka Client 추가

`member-service`, `item-service`, `order-service`, `gateway-server`의 `build.gradle.kts`에서 기존 `dependencies` 블록에 추가한다.

```kotlin
implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")
```

Gateway에는 목적지 인스턴스를 선택할 LoadBalancer도 명시한다. [Gateway의 의존성](gateway-server/build.gradle.kts)은 다음 구성이다.

```kotlin
dependencies {
    implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webflux")
    implementation("org.springframework.cloud:spring-cloud-starter-config")

    implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")
    implementation("org.springframework.cloud:spring-cloud-starter-loadbalancer")
}
```

Eureka Client starter가 있으면 자동 설정이 동작하므로 클라이언트 실행 클래스에 `@EnableDiscoveryClient`를 별도로 붙일 필요는 없다. `@EnableEurekaServer`는 기존 Eureka **서버**에 사용하는 어노테이션이다. [Eureka 공식 문서](https://docs.spring.io/spring-cloud-netflix/reference/spring-cloud-netflix.html)

### 8-2. 클라이언트에 Eureka 서버 위치 지정

네 애플리케이션의 `application.yml`에 아래 `eureka` 블록을 **최상위 항목으로 추가**한다.

```yaml
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka/}
    register-with-eureka: true
    fetch-registry: true
```

| 설정 | 의미 |
| --- | --- |
| `defaultZone` | 등록·조회할 Eureka 서버 주소 |
| `register-with-eureka: true` | 자신의 서비스 이름과 실행 주소를 Eureka에 등록 |
| `fetch-registry: true` | Eureka에서 다른 서비스의 주소 목록을 받아 갱신 |

`defaultZone`은 대소문자를 구분하므로 **`default-zone`으로 바꾸면 안 된다.** 두 boolean 값의 기본값은 `true`지만 여기서는 역할을 보여주기 위해 명시한다. [Eureka 설정 설명](https://docs.spring.io/spring-cloud-netflix/reference/spring-cloud-netflix.html)

등록할 서비스 이름과 포트는 기존 설정을 사용한다. 예를 들어 [주문 서비스 설정](order-service/src/main/resources/application.yml)에는 다음 값이 있다. DB 등 다른 기존 설정은 유지한다.

```yaml
spring:
  application:
    name: order-service

server:
  port: ${SERVER_PORT:8083}
```

이 상태로 실행하면 Eureka Client가 `order-service`라는 이름과 자신의 호스트·포트를 등록한다. 서비스마다 이름을 다음처럼 유지한다.

| 모듈 | `spring.application.name` | 기본 포트 |
| --- | --- | ---: |
| 회원 | `member-service` | 8081 |
| 상품 | `item-service` | 8082 |
| 주문 | `order-service` | 8083 |
| Gateway | `gateway-server` | 8080 |

Gateway에서 **다른 서비스를 찾는 데 필요한 것은 `fetch-registry: true`**다. 다른 애플리케이션이 Gateway 자체를 Eureka로 찾을 필요가 없다면 Gateway의 `register-with-eureka`는 `false`로 두어도 된다. 현재 구현은 둘 다 `true`다.

[Eureka 서버 설정](eureka-server/src/main/resources/application.yml)은 아래 두 값을 `false`로 둔다.

```yaml
eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

이는 단독으로 실행하는 Eureka 서버가 **자신을 클라이언트로 등록하거나 다른 Eureka 서버의 목록을 가져오지 않도록 하는 설정**이다. 클라이언트용 `true` 설정을 서버에 그대로 복사하지 않는다.

### 8-3. Gateway의 라우트 목적지를 서비스 이름으로 변경

[Gateway 설정](gateway-server/src/main/resources/application.yml)의 `spring.cloud.gateway` 부분은 다음과 같다.

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: member-service
              uri: lb://member-service
              predicates:
                - Path=/member,/member/**

            - id: item-service
              uri: lb://item-service
              predicates:
                - Path=/item,/item/**

            - id: order-service
              uri: lb://order-service
              predicates:
                - Path=/order,/order/**
```

기존 `spring.application`, `spring.config.import`는 유지하고 같은 `spring` 블록 안에 병합한다. 같은 파일에 `spring:` 최상위 키를 중복해서 만들지 않는다.

```yaml
- id: order-service          # 이 라우트를 구분하는 이름
  uri: lb://order-service    # Eureka에서 찾을 서비스 이름
  predicates:
    - Path=/order,/order/** # 이 라우트가 처리할 요청 경로
```

- `id`는 라우트 식별자이므로 `order-route`처럼 지어도 된다.
- `lb://` 뒤의 이름은 대상 서비스의 `spring.application.name`과 맞춘다.
- `Path`는 들어온 요청을 선택하는 조건이다. 이 설정에서는 `/order` 접두사를 제거하지 않는다.

`lb`는 LoadBalancer를 사용해 서비스 이름을 실제 호스트·포트로 해석하라는 의미다. [Gateway 공식 문서](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/global-filters.html#reactive-loadbalancer-client-filter)

이처럼 **라우트를 직접 작성할 때는 DiscoveryClient의 자동 라우트 생성 기능을 켤 필요가 없다.** `discovery.locator.enabled`는 등록된 서비스 목록으로부터 라우트를 자동 생성하는 기능이다. 지금처럼 `/member/**`, `/item/**`, `/order/**`를 직접 관리하는 방식에는 필요하지 않다. [자동 라우트 생성 설명](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/the-discoveryclient-route-definition-locator.html)

### 8-4. 등록부터 실제 요청까지의 흐름

1. 주문 서비스가 Eureka에 이름과 주소를 등록하고 주기적으로 heartbeat를 보낸다.
2. Gateway의 Eureka Client가 등록 목록을 받아 캐시하고 갱신한다. 사용자 요청마다 반드시 Eureka 서버에 새로 문의하는 구조는 아니다.
3. 사용자 요청 경로가 `/order/**`에 해당하면 주문 라우트가 선택된다.
4. `lb://order-service`를 보고 LoadBalancer가 주문 서비스 인스턴스 하나를 선택한다.
5. Gateway가 선택한 주소로 원래 경로와 함께 요청을 전달한다.

주문 서비스가 하나면 그 인스턴스로 전달하고 여러 개면 등록된 인스턴스 중 하나를 선택한다. Eureka는 주소 정보를 제공하며 실제 주문 API 요청은 Gateway에서 주문 서비스로 직접 전달된다.

```mermaid
flowchart LR
    U[사용자] -->|API 요청| G[Gateway]
    G -->|선택한 주소로 요청 전달| O[주문 서비스]
    O -.->|자신의 주소 등록 및 heartbeat| E[Eureka]
    E -.->|서비스 주소 목록 제공| G
```

### 8-5. 실행 확인 방법과 Config Server에 공통화하기

업무 모듈의 남은 컴파일 오류를 해결한 뒤 **Config → Eureka → 업무 서비스 → Gateway** 순서로 실행하면 흐름을 확인하기 쉽다.

- `http://localhost:8761`에서 업무 서비스가 등록되어 `UP`으로 표시되는지 확인한다.
- 필요하면 아래 요청으로 등록된 주소와 포트를 확인한다.

```bash
curl -H 'Accept: application/json' \
  http://localhost:8761/eureka/apps
```

- 실제 존재하는 API를 Gateway의 `8080` 포트로 호출하고 대상 서비스 로그에서 요청 수신을 확인한다.

Eureka에 `UP`으로 표시되는 것과 실제 API 호출 성공은 별도로 확인해야 한다. Gateway가 선택할 인스턴스를 찾지 못하면 기본적으로 `503`을 반환한다. [Gateway 동작 설명](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/global-filters.html#reactive-loadbalancer-client-filter)

각 클라이언트의 Eureka 접속 설정이 동일하다면 공통 `eureka` 블록을 `config-server/src/main/resources/config-repo/application.yml`로 옮겨 중앙 관리할 수도 있다. 이 경우 각 클라이언트가 Config Server에서 해당 설정을 정상적으로 받아야 한다. 현재 구현은 클라이언트별 로컬 설정에 두고 Config Server에는 공통 로그 형식만 유지한다.

### 8-6. 2026-12-06 검증과 문서 대조

- `./gradlew :gateway-server:test :eureka-server:test verifyModuleIsolation --offline`: 9초, Gateway·Eureka 테스트 각 1개와 모듈 의존성 검사 통과. Gateway 테스트는 외부 Eureka 등록·목록 조회를 끄고 `lb://` URI·기존 Path·필터 없음 조건을 검사한다. Eureka 테스트는 임의 포트 기동과 자기 등록·목록 조회 비활성화를 검사한다.
- 주문 `mappedBy = "order"`와 `OrderItem.order`, 컨트롤러의 `/order`, 공통 클래스의 모듈 소스 경로를 정적으로 대조했다. 파일 이동 중 경로 문자열이 JPA 매핑·HTTP 경로에 들어간 부분과 모듈 밖으로 이동한 공통 클래스를 복원했다.
- `./gradlew :member-service:compileJava :item-service:compileJava :order-service:compileJava --continue --offline`: 회원 3개·상품 3개·주문 24개 컴파일 오류로 실패. 기존 다른 서비스의 `Order`, `OrderItem`, `Member`, `Item`, `Address`와 Repository 참조가 원인이다. 모듈 의존성 추가로 우회하지 않았다.
- YAML 예제 5개 파싱·문서 로컬 링크 52개·`git diff HEAD --check` 검사 통과. 업무 서비스의 실제 Eureka 등록·Gateway API 프록시, 신규 Boot JAR 빌드와 전체 테스트는 실행하지 않았다. 위 테스트는 실제 서비스 간 통신 성공을 뜻하지 않는다.

| 문서화 대상 | 대조 결과 |
| --- | --- |
| README | 의존성·YAML·등록/조회·LoadBalancer·요청 전달·확인 방법을 본 절에 기록 |
| [PROMPT.md](PROMPT.md) | Eureka 연동 계약과 기존 HTTP 통신 후속 구현 경계를 갱신 |
| Figma | 저장소와 연결된 파일·노드 정보 없음. 동기화 대상으로 등록된 디자인 없음 |
| 포트폴리오 자료 | `portfolio_builder/INFO.md`에 적용 내용과 실행한 검증·미검증 범위를 대조 |
