package jpabook.jpashop.order.application.dto;

public record OrderCommandLine(
		Long itemId,
		int quantity
) {
}
