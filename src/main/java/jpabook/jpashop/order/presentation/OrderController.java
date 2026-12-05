package jpabook.jpashop.order.presentation;

import jakarta.validation.Valid;
import jpabook.jpashop.common.response.ApiResponse;
import jpabook.jpashop.order.application.OrderService;
import jpabook.jpashop.order.application.dto.OrderInfo;
import jpabook.jpashop.order.presentation.dto.CreateOrderRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	public ResponseEntity<ApiResponse<OrderInfo>> create(
			@Valid @RequestBody CreateOrderRequest request
	) {
		OrderInfo orderInfo = orderService.save(request.toCommand());

		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok(orderInfo));
	}
}
