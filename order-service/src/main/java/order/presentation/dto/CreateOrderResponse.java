package jpabook.jpashop.order.presentation.dto;

import jpabook.jpashop.order.application.dto.OrderInfo;
import jpabook.jpashop.order.domain.Delivery;
import jpabook.jpashop.order.domain.OrderItem;
import jpabook.jpashop.order.domain.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record CreateOrderResponse(
		Long id,
		String memberName,
		List<OrderItem> orderItems,
		Delivery delivery,
		LocalDateTime orderDate,
		OrderStatus orderStatus
) {
	public static CreateOrderResponse from(OrderInfo orderInfo) {
		return new CreateOrderResponse(
				orderInfo.id(),
				orderInfo.member().getUsername(),
				orderInfo.orderItems(),
				orderInfo.delivery(),
				orderInfo.orderDate(),
				orderInfo.orderStatus()
		);
	}
}
