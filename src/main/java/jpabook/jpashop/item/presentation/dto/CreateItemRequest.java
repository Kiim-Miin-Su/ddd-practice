package jpabook.jpashop.item.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jpabook.jpashop.item.application.dto.CreateItemCommand;
import jpabook.jpashop.item.domain.Category;
import lombok.NonNull;

import java.util.List;

public record CreateItemRequest(
		@NotBlank String name,
		@NonNull Integer price,
		List<Category> categories,
		int stockQuantity
) {
	public CreateItemCommand toCommand() {
		return new CreateItemCommand(this.name, this.price, this.stockQuantity, this.categories);
	}
}
