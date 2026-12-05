package jpabook.jpashop.order.application.dto;

import jpabook.jpashop.member.domain.Member;
import jpabook.jpashop.order.domain.Delivery;
import jpabook.jpashop.order.domain.Order;
import jpabook.jpashop.order.domain.OrderItem;
import jpabook.jpashop.order.domain.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record OrderInfo(
		Long id,
		Member member,
		List<OrderItem> orderItems,
		Delivery delivery,
		LocalDateTime orderDate,
		OrderStatus orderStatus
) {
	public static OrderInfo from(Order order) {
		return new OrderInfo(
				order.getOrderId(),
				order.getMember(),
				order.getOrderItems(),
				order.getDelivery(),
				order.getOrderDate(),
				order.getStatus()
		);
	}
}
