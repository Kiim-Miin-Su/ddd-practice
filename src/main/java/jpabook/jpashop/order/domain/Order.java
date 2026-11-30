package jpabook.jpashop.order.domain;

import jakarta.persistence.*;
import jpabook.jpashop.member.domain.Member;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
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

	private LocalDateTime orderDate;

	@Enumerated(EnumType.STRING) // default = ORDINAL: 숫자로 매핑되는데 중간에 다른 상태가 추가되면 싹다 교체해야 됨.
	private OrderStatus status; // [ORDER, CANCEL]

	//===연관관계 메서드===// (애그리거트)
	public void setMember(Member member) {
		this.member = member; // 주문의 주인 설정.
		member.getOrders().add(this); // 멤버에 해당 주문 넣기.
	}

	public void addOrderItem(OrderItem orderItem) {
		this.orderItems.add(orderItem);
		orderItem.setOrder(this);
	}

	public void setDelivery(Delivery delivery) {
		this.delivery = delivery;
		delivery.setOrder(this);
	}

	private void transitionTo(OrderStatus next) {
		if (!this.status.canTransitionTo(next)) throw new IllegalStateException("this order has been canceled");

		this.status = next;
	}
}
