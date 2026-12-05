package jpabook.jpashop.item.application.dto;

import jpabook.jpashop.item.domain.Category;
import jpabook.jpashop.item.domain.Item;

import java.util.List;

public record ItemView(
		Long id,
		String name,
		Integer price,
		int stockQuantity,
		List<Category> categories
) {
	public static ItemView from(Item item) {
		return new ItemView(item.getId(), item.getName(), item.getPrice(), item.getStockQuantity(), item.getCategories());
	}
}
