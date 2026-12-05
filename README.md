# 회원·상품·주문 API를 DDD 4계층으로 읽기

이 문서는 회원 가입·목록 조회, 상품 목록 조회와 주문 생성을 표현·응용·도메인·인프라 계층에 대응해 설명한다. 2026-12-05 기준 도메인 모듈 분리 직전의 학습 구현과 검증 범위를 기록한다. 현재는 하나의 Gradle 프로젝트 안에 도메인별 패키지가 있으며, `OrderService`가 회원·상품·주문 Repository를 함께 사용한다.

## 1. 요청과 응답

| 항목 | 현재 구현 |
| --- | --- |
| HTTP 메서드와 경로 | `POST /member/signup` |
| 요청 형식 | `Content-Type: application/json`, JSON 본문 |
| 성공 응답 | `201 Created`, JSON 본문 |
| 서버 포트 | `8080` ([설정](src/main/resources/application.yml)) |

요청 본문은 [SignupRequest](src/main/java/jpabook/jpashop/member/presentation/dto/SignupRequest.java)의 필드처럼 주소를 별도 객체로 감싸지 않는다.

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

`username`, `password`, `email`에는 `@NotBlank`가, `email`에는 `@Email`이 선언되어 있다. [MemberController.signup()](src/main/java/jpabook/jpashop/member/presentation/MemberController.java)은 `@Valid`로 요청 DTO의 검증을 실행한다. 주소 필드에는 별도 검증 어노테이션이 없다. 비밀번호는 [PasswordConfig](src/main/java/jpabook/jpashop/config/PasswordConfig.java)의 `BCryptPasswordEncoder`로 인코딩한 뒤 회원 엔티티에 저장한다.

비밀번호에는 `@Length(min = 4)`도 선언되어 있어 최소 4글자인지 검사한다. 기존 수치 검증 어노테이션 `@Min`은 제거했다.

성공하면 컨트롤러가 [SignupResponse](src/main/java/jpabook/jpashop/member/presentation/dto/SignupResponse.java)를 [ApiResponse](src/main/java/jpabook/jpashop/common/response/ApiResponse.java)의 `data`에 담아 반환한다. 응답에는 회원 ID가 포함되고 비밀번호는 포함되지 않는다. 아래 `id`는 예시이며 실제 값은 저장 시 생성된다. `ApiResponse`의 값이 `null`인 필드는 JSON에서 제외된다.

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

회원 이름이나 이메일이 이미 존재하면 [MemberService](src/main/java/jpabook/jpashop/member/application/MemberService.java)가 회원별 예외를 던진다. [MemberExceptionHandler](src/main/java/jpabook/jpashop/member/domain/exception/MemberExceptionHandler.java)는 해당 예외의 오류 코드와 메시지를 사용해 `409 Conflict`와 `ApiResponse.fail(...)`을 반환한다. 예를 들어 `memberA`라는 회원 이름이 중복되면 다음 형태다.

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
| 표현 계층 (Presentation) | [MemberController](src/main/java/jpabook/jpashop/member/presentation/MemberController.java), [SignupRequest](src/main/java/jpabook/jpashop/member/presentation/dto/SignupRequest.java), [SignupResponse](src/main/java/jpabook/jpashop/member/presentation/dto/SignupResponse.java), [MemberAddressResponse](src/main/java/jpabook/jpashop/member/presentation/dto/MemberAddressResponse.java) | HTTP 요청을 응용 계층 명령으로 바꾸고 결과를 HTTP 응답으로 변환 |
| 응용 계층 (Application) | [MemberService](src/main/java/jpabook/jpashop/member/application/MemberService.java), [SignupCommand](src/main/java/jpabook/jpashop/member/application/dto/SignupCommand.java), [MemberView](src/main/java/jpabook/jpashop/member/application/dto/MemberView.java) | 중복 확인, 비밀번호 인코딩, 회원 저장을 조정하고 결과 DTO 반환 |
| 도메인 계층 (Domain) | [Member](src/main/java/jpabook/jpashop/member/domain/Member.java), [Address](src/main/java/jpabook/jpashop/member/domain/vo/Address.java), [MemberRepository](src/main/java/jpabook/jpashop/member/domain/MemberRepository.java), [회원 예외](src/main/java/jpabook/jpashop/member/domain/exception) | 회원·주소와 저장소 계약, 회원 오류 코드 표현 |
| 인프라 계층 (Infrastructure) | [MemberRepositoryImpl](src/main/java/jpabook/jpashop/member/infra/MemberRepositoryImpl.java), [MemberJpaRepository](src/main/java/jpabook/jpashop/member/infra/MemberJpaRepository.java) | 도메인 저장소 계약을 Spring Data JPA로 구현 |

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

2026-12-05 실행에서는 `compileJava`와 `compileTestJava`가 통과했지만 테스트 5개 모두 애플리케이션 컨텍스트 생성 단계에서 실패했다. 원인은 `Failed to determine a suitable driver class`다. 현재 빌드에는 H2 의존성이 없고, 메인·테스트 설정의 datasource 항목도 주석 처리되어 있다. 이번 커밋에서는 빌드·DB 설정을 변경하지 않았다.

2026-11-30에는 테스트 5개가 통과한 이력이 있다. [MemberRepositoryTest](src/test/java/jpabook/jpashop/member/MemberRepositoryTest.java)의 회원 가입·사용자명 중복·이메일 중복·이름 변경 4개와 [JpashopApplicationTests](src/test/java/jpabook/jpashop/JpashopApplicationTests.java)의 컨텍스트 로딩 1개다. 회원 가입 테스트는 `MemberView.city()`와 비밀번호 인코딩 결과를 확인한다. 이 테스트들은 서비스를 직접 호출하므로 컨트롤러의 `@Valid`와 비밀번호 `@Length(min = 4)` 동작을 검증하지 않는다. 이전 통과 결과를 현재 설정의 통과 근거로 사용하지 않는다.

프로젝트 실행 클래스패스의 Hibernate Validator로 `SignupRequest`를 별도 검사했다. 영문·숫자 각각 3글자는 실패하고 4글자는 통과했으며, 공백 4글자는 `@NotBlank`로 실패했다. 총 5가지 입력을 확인한 일회성 검사로, 저장소의 자동 회귀 테스트나 HTTP 요청 테스트에 포함되지는 않는다.

[테스트 설정](src/test/resources/application.yml)의 `jdbc:h2:mem:jpashop-member-test`와 `ddl-auto: create`는 현재 주석 상태다. 이 파일만으로 인메모리 DB 실행이 보장되지 않는다.

2026-12-05 별도 임시 Java 검사에서는 요청→Command 변환, 전량 주문을 포함한 재고 차감, 주문·배송 초기 상태, 양방향 참조, 가격·총액, 취소 시 재고 복원, 중복 취소·재고 부족·0/음수 주문 수량·배송 완료 후 취소 거부와 거부 시 상태 보존 등 12개 검사를 통과했다. 프로젝트 실행 클래스패스로 도메인 객체를 직접 호출한 일회성 검사이며, 저장소의 회귀 테스트에 추가하지 않았다.

주문 서비스의 DB 저장·롤백, cascade에 의한 INSERT, HTTP 요청 검증과 응답 직렬화는 이번에 실행하지 않았다. [메인 DB 설정](src/main/resources/application.yml)의 H2 TCP 연결과 `ddl-auto: create`도 현재 주석 상태다.

## 5. 회원·상품 목록 조회의 4계층 흐름

| API | 응용 계층 반환값 | 표현 계층 응답 | 구현 범위 |
| --- | --- | --- | --- |
| `POST /member/signup` | `MemberView` | `201`, `ApiResponse<SignupResponse>` | 중복 확인·비밀번호 인코딩·저장 |
| `GET /member/all` | `List<MemberView>` | `200`, `ApiResponse<List<SignupResponse>>` | 전체 회원 조회, 기존 회원 응답 DTO 재사용 |
| `GET /item` | `List<ItemView>` | `200`, `ApiResponse<List<ItemResponse>>` | 전체 상품 조회 |

두 목록 조회에는 페이징·정렬 조건이 없다. 상품 생성은 `CreateItemRequest → CreateItemCommand → Item.create()` 변환까지만 작성했으며, 생성용 HTTP 엔드포인트와 응용 서비스 메서드는 아직 없다.

| 계층 | 회원 목록 | 상품 목록 | 학습 내용 |
| --- | --- | --- | --- |
| 표현 | [MemberController.findAll()](src/main/java/jpabook/jpashop/member/presentation/MemberController.java) | [ItemController.findAll()](src/main/java/jpabook/jpashop/item/presentation/ItemController.java) | 응용 DTO를 응답 DTO로 바꾸고 HTTP 상태와 `ApiResponse` 구성 |
| 응용 | [MemberService.findAll()](src/main/java/jpabook/jpashop/member/application/MemberService.java) | [ItemService.findAll()](src/main/java/jpabook/jpashop/item/application/ItemService.java) | `@Transactional(readOnly = true)` 안에서 조회 후 View로 변환 |
| 도메인 | [MemberRepository.findAll()](src/main/java/jpabook/jpashop/member/domain/MemberRepository.java) | [ItemRepository](src/main/java/jpabook/jpashop/item/domain/ItemRepository.java) | 응용 서비스가 사용할 저장소 인터페이스 정의 |
| 인프라 | [MemberRepositoryImpl](src/main/java/jpabook/jpashop/member/infra/MemberRepositoryImpl.java) | [ItemRepositoryImpl](src/main/java/jpabook/jpashop/item/infra/ItemRepositoryImpl.java), [ItemJpaRepository](src/main/java/jpabook/jpashop/item/infra/ItemJpaRepository.java) | 도메인 저장소 인터페이스를 구현하고 회원 목록은 Spring Data JPA, 상품 목록은 EntityManager의 JPQL로 조회 |

호출은 `Controller → Service → Repository 구현체`로 이어진다. 회원 조회는 `JpaRepository`, 상품 목록 조회는 `EntityManager.createQuery("select i from Item i", Item.class)`를 사용한다. 소스 의존성에서는 서비스가 도메인의 저장소 인터페이스를 사용하고, 인프라 구현체가 그 인터페이스를 구현한다. `MemberRepositoryImpl`에 남긴 JPQL 코드는 주석이며 실제 조회는 Spring Data JPA에 위임한다.

회원 응답은 `MemberView`에서 주소 문자열을 받아 `MemberAddressResponse.of(...)`로 묶는다. 따라서 표현 계층의 주소 응답 DTO는 도메인 `Address`를 직접 참조하지 않는다. 상품의 `ItemView`·`ItemResponse`와 생성 DTO는 아직 `List<Category>` 엔티티를 직접 담는다. 회원과 같은 수준의 DTO 분리가 끝난 상태는 아니다.

### 회원 이름 변경과 변경 감지

`MemberService.updateMemberUsername(memberId, username)`은 트랜잭션 안에서 이름 중복을 확인하고 회원을 조회한 뒤 `Member.changeUsername(username)`을 호출한다. 별도 `save()` 호출 없이 관리 중인 엔티티의 변경을 트랜잭션 종료 시 반영하는 학습 코드다. 현재 도메인 메서드의 이름 길이 검사는 주석 처리되어 있다.

`MemberService.findUser(memberId)`는 회원을 조회해 ID가 포함된 `MemberView`로 반환한다. 회원이 없으면 `IllegalArgumentException`을 던진다. 이름 변경과 단건 조회는 응용 서비스에만 있으며, 대응하는 컨트롤러 엔드포인트는 아직 없다.

`회원가입_유저이름_변경()` 테스트는 테스트 메서드 전체를 하나의 트랜잭션으로 묶지 않는다. 가입 후 이름을 `kiim`에서 `minsu`로 바꾸고, 서비스의 별도 조회와 저장소의 `existsByUsername("minsu")`로 변경이 반영됐는지 확인한다. 이름 변경 시 중복·없는 ID에 대한 실패 경로는 이 테스트에서 검증하지 않는다.

## 6. 도메인 객체의 상태와 연관관계

| 객체 | 변경한 메서드·설정 | 현재 역할 |
| --- | --- | --- |
| [Item](src/main/java/jpabook/jpashop/item/domain/Item.java) | `create()`, `increaseQuantity()`, `decreaseQuantity()` | 추상 클래스를 구체 클래스로 바꾸고 전체 setter를 제거해 생성과 재고 변경을 메서드로 표현 |
| [NotEnoughStockException](src/main/java/jpabook/jpashop/item/domain/exception/NotEnoughStockException.java) | `RuntimeException` 상속 | 재고 감소 조건을 만족하지 못하면 던지는 도메인 예외 |
| [Order](src/main/java/jpabook/jpashop/order/domain/Order.java) | `create()`, `cancle()`, `getTotalPrice()`, 연관관계 메서드 | 회원·배송·주문상품 연결, 주문일시 설정, 취소 및 총액 계산 |
| [OrderItem](src/main/java/jpabook/jpashop/order/domain/OrderItem.java) | `create()`, `cancel()`, `getTotalPrice()` | 수량·재고 검사, 주문가격 기록, 재고 차감·복원과 항목 금액 계산 |
| [Delivery](src/main/java/jpabook/jpashop/order/domain/Delivery.java) | `status = READY` | 새 배송의 초기 상태 설정 |
| `Order.orderItems`, `Order.delivery` | `cascade = ALL`, 배송 `LAZY` | 주문에서 주문 항목·배송으로 영속성 작업 전파, 배송 지연 조회 지정 |
| [Category](src/main/java/jpabook/jpashop/item/domain/Category.java) | `addChildCategory()`, 상품·부모 `LAZY` | 자식 목록과 부모 참조를 함께 설정하고 지연 조회 지정 |

`cascade = ALL`에는 삭제 전파도 포함된다. 주문 생성 서비스와 `POST /order`는 작성했으며, 취소는 도메인 메서드 `Order.cancle()`까지만 있다. 취소 서비스와 HTTP API는 아직 없다.

### 주문 생성 계약과 모듈 분리 전 구조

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
| 표현 | [OrderController](src/main/java/jpabook/jpashop/order/presentation/OrderController.java), [CreateOrderRequest](src/main/java/jpabook/jpashop/order/presentation/dto/CreateOrderRequest.java), `CreateOrderLine`, `DeliverRequest` | 요청 검증과 Command 변환, `201` 응답 구성 |
| 응용 | [OrderService](src/main/java/jpabook/jpashop/order/application/OrderService.java), `CreateOrderCommand`, `OrderCommandLine`, `DeliveryCommand`, `OrderInfo` | 트랜잭션 안에서 회원·상품 조회, 주소·배송 생성, 주문상품·주문 생성 호출과 저장 |
| 도메인 | `Order`, `OrderItem`, `Delivery`, [OrderRepository](src/main/java/jpabook/jpashop/order/domain/OrderRepository.java), `Item.decreaseQuantity()` | 주문 생성·취소 규칙, 재고 변경, 주문 저장 계약 |
| 인프라 | [OrderRepositoryImpl](src/main/java/jpabook/jpashop/order/infrastructure/OrderRepositoryImpl.java), `OrderJpaRepository` | `OrderRepository.save()`를 Spring Data JPA에 위임 |

`CreateOrderRequest.orderLines`는 `List<OrderCommandLine>`으로, `DeliverRequest`는 `DeliveryCommand`로 변환된다. 서비스는 상품 ID로 조회한 `Item`과 수량을 `OrderItem.create()`에 넘긴다. 이 팩터리는 상품가격을 주문가격으로 기록하고 재고를 차감한다. `Order.create()`에는 `orderItems.toArray(OrderItem[]::new)`로 변환한 배열을 전달한다. 현재 팩터리가 `OrderItem...` 가변 인자를 받기 때문이다.

주문일시는 `Order.create()`에서, 초기 주문·배송 상태는 엔티티 필드에서 설정한다. 생성 요청에 가격·상태·주문일시를 받지 않는다. 배송과 주문상품은 주문에 연결하고 `OrderRepository.save(order)`로 함께 저장하도록 구성했다.

현재 컨트롤러 반환 타입은 `ApiResponse<OrderInfo>`다. `OrderInfo`가 `Member`, `List<OrderItem>`, `Delivery` 엔티티를 직접 포함한다. `Member`의 비밀번호 필드와 양방향 참조가 응답에 노출될 수 있고 순환 직렬화 문제가 있어 응답 계약 정리가 필요하다. 작성된 `CreateOrderResponse`는 아직 컨트롤러에서 사용하지 않으며 이 DTO 역시 일부 엔티티를 포함한다. 정상 JSON 응답을 HTTP로 확인한 상태는 아니다.

도메인 모듈 분리는 다음 학습 단계다. 현재 주문 서비스의 여러 Repository 사용, 도메인 간 엔티티 연관관계, `OrderCommandLine`의 사용하지 않는 표현 DTO import와 엔티티를 포함한 응답 구조가 남아 있다.

## 7. 미완료 항목과 문서 대조

이전 재고 예외의 메시지 누락은 `13bca3c`에서 문자열 생성자에 `super(message)`를 추가해 수정됐다. 이번 변경에서는 전량 주문을 허용하고 주문상품 생성 시 재고를 차감하도록 연결했다. 아래 항목은 분리 전 단계에서 남아 있는 제한사항이다.

- `Item.decreaseQuantity()`를 직접 호출하면 0/음수 수량을 거부하지 않는다. 주문상품 생성 경로는 `OrderItem.create()`에서 양수 검사를 먼저 수행한다.
- 주소가 `null`인 `Member`를 `MemberView.from()`에 전달하면 `NullPointerException`이 발생한다. 현재 회원 테스트는 주소가 있는 경우만 다룬다.
- 회원 이름 변경의 길이 제한은 현재 비활성화되어 있다.
- 상품 응답의 `Category` 엔티티와 양방향 연관관계를 HTTP로 직렬화하는 동작은 확인하지 않았다.
- 주문 응답 DTO 정리, 주문 전용 회귀 테스트, DB·HTTP 검증과 도메인 모듈 분리는 미완료다.

| 문서화 대상 | 2026-12-05 대조 결과 |
| --- | --- |
| README | 기존 회원·상품 설명에 주문 생성 계약, 재고 차감·취소, 모듈 분리 전 구조와 최신 검증 결과를 반영 |
| `PROMPT.md` | 저장소 내 파일 없음 |
| Figma | 저장소와 기존 프로젝트 기록에 연결된 파일·노드 정보 없음 |
| 포트폴리오 자료 | 별도 작업 공간의 `portfolio_builder/INFO.md`에 이번 학습 범위·검증·미완료 항목을 기록 |

이 기록은 학습 코드와 로컬 검증을 설명한다. 원격 반영 여부는 해당 Git 커밋·브랜치로 확인하며, 주문 API의 HTTP 검증이나 운영 배포 완료를 뜻하지 않는다.
