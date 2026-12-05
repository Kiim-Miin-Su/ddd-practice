package jpabook.jpashop.order.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jpabook.jpashop.order.application.dto.OrderCommandLine;

public record CreateOrderLine(
		@NotNull Long itemId,
		@Positive int quantity
) {
	public OrderCommandLine toCommand() {
		return new OrderCommandLine(this.itemId, this.quantity);
	}
}
