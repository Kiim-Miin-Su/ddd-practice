package jpabook.jpashop.order.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jpabook.jpashop.order.application.dto.DeliveryCommand;

public record DeliverRequest(
		@NotBlank String city,
		@NotBlank String street,
		@NotBlank String zipcode
) {
	public DeliveryCommand toCommand() {
		return new DeliveryCommand(city, street, zipcode);
	}
}
