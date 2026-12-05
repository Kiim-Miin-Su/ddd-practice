package jpabook.jpashop.order.domain;

import jakarta.persistence.*;
import jpabook.jpashop.member.domain.Member;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "order_id")
	private Long orderId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "member_id")
	private Member member;

	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL) // persist, delete 전파
	private List<OrderItem> orderItems = new ArrayList<>();

	@OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
	@JoinColumn(name = "delivery_id") // 주인
	private Delivery delivery;

	@Setter(AccessLevel.PRIVATE)
	private LocalDateTime orderDate;

	@Enumerated(EnumType.STRING) // default = ORDINAL: 숫자로 매핑되는데 중간에 다른 상태가 추가되면 싹다 교체해야 됨.
	private OrderStatus status = OrderStatus.ORDER; // [ORDER, CANCEL]

	//===연관관계 메서드===// (애그리거트)
	public void setMember(Member member) {
		this.member = member; // 주문의 주인 설정.
		member.getOrders().add(this); // 멤버에 해당 주문 넣기.
	}

	public void addOrderItem(OrderItem orderItem) {
		this.orderItems.add(orderItem);
		orderItem.assignOrder(this);
	}

	public void setDelivery(Delivery delivery) {
		this.delivery = delivery;
		delivery.setOrder(this);
	}

	public void transitionTo(OrderStatus next) {
		if (!this.status.canTransitionTo(next)) throw new IllegalStateException("this order has been canceled");

		this.status = next;
	}

	public static Order create(Member member, Delivery delivery, OrderItem... orderItems) {
		Order order = new Order();
		order.setMember(member);
		order.setDelivery(delivery);
		for (OrderItem orderItem : orderItems) {
			order.addOrderItem(orderItem);
		}
		order.setOrderDate(LocalDateTime.now());

		return order;
	}

	// Business Logic

	/**
	 * 주문 취소
	 */
	public void cancle() {
		if (this.delivery.getStatus() == DeliveryStatus.COMPLETE) throw new IllegalStateException("이미 배송완료 된 상품입니다.");

		this.transitionTo(OrderStatus.CANCEL);
		for (OrderItem orderItem : this.orderItems) {
			orderItem.cancel();
		}
	}

	// 조회 로직
	public int getTotalPrice() {
		return this.orderItems.stream().mapToInt(OrderItem::getTotalPrice).sum();
	}


}
