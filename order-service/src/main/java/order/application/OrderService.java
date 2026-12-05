package jpabook.jpashop.order.application;

import jpabook.jpashop.item.domain.Item;
import jpabook.jpashop.item.domain.ItemRepository;
import jpabook.jpashop.member.domain.Member;
import jpabook.jpashop.member.domain.MemberRepository;
import jpabook.jpashop.member.domain.vo.Address;
import jpabook.jpashop.order.application.dto.CreateOrderCommand;
import jpabook.jpashop.order.application.dto.DeliveryCommand;
import jpabook.jpashop.order.application.dto.OrderCommandLine;
import jpabook.jpashop.order.application.dto.OrderInfo;
import jpabook.jpashop.order.domain.Delivery;
import jpabook.jpashop.order.domain.Order;
import jpabook.jpashop.order.domain.OrderItem;
import jpabook.jpashop.order.domain.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

	private final OrderRepository orderRepository;
	private final MemberRepository memberRepository;
	private final ItemRepository itemRepository;

	@Transactional
	public OrderInfo save(CreateOrderCommand command) {
		Member member = this.memberRepository.findById(command.memberId())
				.orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

		DeliveryCommand deliveryCommand = command.delivery();

		Address address = Address.of(
				deliveryCommand.city(),
				deliveryCommand.street(),
				deliveryCommand.zipcode()
		);

		Delivery delivery = new Delivery();
		delivery.setAddress(address);

		List<OrderItem> orderItems = new ArrayList<>();
		for (OrderCommandLine line : command.orderItems()) {
			Item item = this.itemRepository.findById(line.itemId())
					.orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다: %s.".formatted(line.itemId())));

			OrderItem orderItem = OrderItem.create(item, line.quantity());

			orderItems.add(orderItem);
		}

		Order order = Order.create(member, delivery, orderItems.toArray(OrderItem[]::new));

		return OrderInfo.from(this.orderRepository.save(order));
	}
}
