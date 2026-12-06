package jpabook.jpashop.order.application.dto;

import java.util.List;

public record CreateOrderCommand(
		Long memberId,
		List<OrderCommandLine> orderItems,
		DeliveryCommand delivery
) {
}
