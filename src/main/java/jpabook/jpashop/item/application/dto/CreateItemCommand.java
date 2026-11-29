package jpabook.jpashop.item.application.dto;

import jakarta.validation.constraints.NotBlank;
import jpabook.jpashop.item.domain.Category;
import jpabook.jpashop.item.domain.Item;
import lombok.NonNull;

import java.util.List;

public record CreateItemCommand(
		@NotBlank String name,
		@NonNull Integer price,
		int stockQuantity,
		List<Category> categories
) {
	public Item to() {
		return Item.create(this.name, this.price, this.stockQuantity, this.categories);
	}
}
