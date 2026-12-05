package jpabook.jpashop.order.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jpabook.jpashop.order.application.dto.CreateOrderCommand;
import jpabook.jpashop.order.application.dto.OrderCommandLine;

import java.util.List;

public record CreateOrderRequest(
		@NotNull Long memberId,
		@NotEmpty List<@NotNull @Valid CreateOrderLine> orderLines,
		@NotNull @Valid DeliverRequest delivery
) {
	public CreateOrderCommand toCommand() {
		List<OrderCommandLine> lines = this.orderLines.stream()
				.map(CreateOrderLine::toCommand)
				.toList();

		return new CreateOrderCommand(
				this.memberId,
				lines,
				this.delivery.toCommand()
		);
	}
}
