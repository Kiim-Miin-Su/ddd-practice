package jpabook.jpashop.item.domain;

import jakarta.persistence.*;
import jpabook.jpashop.item.domain.exception.NotEnoughStockException;
import jpabook.jpashop.order.domain.OrderItem;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "dtype")
@Getter
public class Item {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "item_id")
	private Long id;

	@OneToMany(mappedBy = "item")
	private List<OrderItem> orderItems = new ArrayList<>();

	private String name;
	private Integer price;
	private int stockQuantity;

	@ManyToMany(mappedBy = "items", fetch = FetchType.LAZY)
	private List<Category> categories = new ArrayList<>();

	private Item(String name, Integer price, int stockQuantity, List<Category> categories) {
		this.name = name;
		this.price = price;
		this.stockQuantity = stockQuantity;
		this.categories = categories;
	}

	protected Item() {
	}

	public static Item create(String name, Integer price, int stockQuantity, List<Category> categories) {
		return new Item(name, price, stockQuantity, categories);
	}

	// Business Logic

	/**
	 *
	 * @param quantity you want to increase
	 */
	public void increaseQuantity(int quantity) {
		if (quantity <= 0) throw new IllegalArgumentException("quantity must be greater than 0");
		this.stockQuantity += quantity;
	}

	/**
	 *
	 * @param quantity you want to decrease
	 */
	public void decreaseQuantity(int quantity) {
		if (this.stockQuantity < quantity)
			throw new NotEnoughStockException("quantity must be greater than item's stock quantity");

		this.stockQuantity -= quantity;
	}
}
