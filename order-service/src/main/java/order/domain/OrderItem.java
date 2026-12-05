package jpabook.jpashop.order.domain;

import jakarta.persistence.*;
import jpabook.jpashop.item.domain.Item;
import lombok.*;

@Entity
@ToString
@EqualsAndHashCode
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "order_item_id")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "item_id")
	private Item item;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "order_id")
	private Order order = null;

	private Integer orderPrice;
	private Integer quantity;

	private OrderItem(Item item, Integer quantity) {
		this.item = item;
		this.orderPrice = item.getPrice();
		this.quantity = quantity;
	}

	public void assignOrder(Order order) {
		this.order = order;
	}

	// business logic
	public void cancel() {
		this.getItem().increaseQuantity(this.quantity);
	}

	public int getTotalPrice() {
		return orderPrice * quantity;
	}

	public static OrderItem create(Item item, int quantity) {
		if (quantity <= 0) throw new IllegalArgumentException("quantity must be greater than 0");
		if (item == null) throw new IllegalArgumentException("item must not be null");
		if (item.getStockQuantity() < quantity)
			throw new IllegalArgumentException("quantity must be greater than item's stock quantity");

		item.decreaseQuantity(quantity);
		return new OrderItem(item, quantity);
	}
}
