package jpabook.jpashop.order.application.dto;

import jpabook.jpashop.order.presentation.dto.CreateOrderLine;

public record OrderCommandLine(
		Long itemId,
		int quantity
) {
}
