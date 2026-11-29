# 회원·상품 API를 DDD 4계층으로 읽기

이 문서는 현재 코드의 회원 가입·목록 조회와 상품 목록 조회를 표현·응용·도메인·인프라 계층에 대응해 설명한다. 2026-11-30까지의 학습 구현과 검증 범위를 기록한다.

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

2026-11-30 최신 실행 결과는 테스트 5개 통과다. [MemberRepositoryTest](src/test/java/jpabook/jpashop/member/MemberRepositoryTest.java)의 회원 가입·사용자명 중복·이메일 중복·이름 변경 4개와 [JpashopApplicationTests](src/test/java/jpabook/jpashop/JpashopApplicationTests.java)의 컨텍스트 로딩 1개를 포함한다. 회원 가입 테스트는 `MemberView.city()`와 비밀번호 인코딩 결과를 확인한다. 이 테스트들은 서비스를 직접 호출하므로 컨트롤러의 `@Valid`와 비밀번호 `@Length(min = 4)` 동작을 검증하지 않는다.

프로젝트 실행 클래스패스의 Hibernate Validator로 `SignupRequest`를 별도 검사했다. 영문·숫자 각각 3글자는 실패하고 4글자는 통과했으며, 공백 4글자는 `@NotBlank`로 실패했다. 총 5가지 입력을 확인한 일회성 검사로, 저장소의 자동 회귀 테스트나 HTTP 요청 테스트에 포함되지는 않는다.

[테스트 설정](src/test/resources/application.yml)에서 `jdbc:h2:mem:jpashop-member-test`와 `ddl-auto: create`를 공통으로 지정한다. 테스트 클래스에 있던 개별 DB 설정은 이 파일로 옮겼다. 이 프로젝트의 테스트 설정이 인메모리 DB 사용을 보장한다.

새 목록 조회 API의 HTTP 요청·응답 직렬화, 상품 저장소 CRUD, 연관관계의 영속성 전파는 현재 자동 테스트로 검증하지 않았다. 재고 경계값과 주소 누락에 대한 별도 Java 호출 결과는 아래 미완료 항목에 기록했다.

기본 [DB 설정](src/main/resources/application.yml)은 로컬 H2 TCP 연결과 `ddl-auto: create`를 사용한다. 기본 설정으로 앱을 시작하면 연결된 DB 스키마에 영향을 줄 수 있으므로 실행 환경의 DB 설정을 먼저 확인해야 한다.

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
| [Order](src/main/java/jpabook/jpashop/order/domain/Order.java) | `setMember()`, `addOrderItem()`, `setDelivery()` | 한 메서드에서 연관관계 양쪽 참조 설정 |
| `Order.orderItems`, `Order.delivery` | `cascade = ALL`, 배송 `LAZY` | 주문에서 주문 항목·배송으로 영속성 작업 전파, 배송 지연 조회 지정 |
| [Category](src/main/java/jpabook/jpashop/item/domain/Category.java) | `addChildCategory()`, 상품·부모 `LAZY` | 자식 목록과 부모 참조를 함께 설정하고 지연 조회 지정 |

`cascade = ALL`에는 삭제 전파도 포함된다. 연관관계 편의 메서드와 cascade 설정을 추가했지만, 주문 생성·취소 서비스나 HTTP API까지 구현한 것은 아니다.

## 7. 미완료 항목과 문서 대조

이전 재고 예외의 메시지 누락은 `13bca3c`에서 문자열 생성자에 `super(message)`를 추가해 수정됐다. 현재 재고 경계값과 주소 누락 문제는 남아 있다. 아래 호출 결과는 앞선 일회성 Java 확인이며 회귀 테스트로 추가한 것은 아니다.

- `Item` 재고가 5일 때 `decreaseQuantity(5)`는 `rest <= 0` 조건으로 예외를 던진다. `decreaseQuantity(0)`은 허용되고 `decreaseQuantity(-1)`은 재고를 6으로 늘린다.
- 주소가 `null`인 `Member`를 `MemberView.from()`에 전달하면 `NullPointerException`이 발생한다. 현재 회원 테스트는 주소가 있는 경우만 다룬다.
- 회원 이름 변경의 길이 제한은 현재 비활성화되어 있다.
- 상품 응답의 `Category` 엔티티와 양방향 연관관계를 HTTP로 직렬화하는 동작은 확인하지 않았다.

| 문서화 대상 | 2026-11-30 대조 결과 |
| --- | --- |
| README | 회원 가입·목록·단건 조회·이름 변경, 상품 목록·생성 DTO, 재고·연관관계, 테스트 결과를 현재 코드와 대조 |
| `PROMPT.md` | 저장소 내 파일 없음 |
| Figma | 저장소와 기존 프로젝트 기록에 연결된 파일·노드 정보 없음 |
| 포트폴리오 자료 | 별도 작업 공간의 `portfolio_builder/INFO.md`에 이번 학습 범위·검증·미완료 항목을 기록 |

이 기록은 학습 코드와 로컬 검증을 설명한다. 새 API의 HTTP 검증, 원격 push, 운영 배포를 완료했다는 의미는 아니다.
