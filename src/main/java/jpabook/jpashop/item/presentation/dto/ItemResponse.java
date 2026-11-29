package jpabook.jpashop.item.presentation.dto;

import jpabook.jpashop.item.application.dto.ItemView;
import jpabook.jpashop.item.domain.Category;
import lombok.NonNull;

import java.util.List;

public record ItemResponse(
		@NonNull String name,
		@NonNull Integer price,
		List<Category> categories,
		int stockQuantity
) {
	public static ItemResponse from(ItemView itemView) {
		return new ItemResponse(itemView.name(), itemView.price(), itemView.categories(), itemView.stockQuantity());
	}
}
