package jpabook.jpashop.order.application.dto;

public record DeliveryCommand(
		String city,
		String street,
		String zipcode
) {
}
