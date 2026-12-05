package jpabook.jpashop.order.infrastructure;

import jpabook.jpashop.order.domain.Order;
import jpabook.jpashop.order.domain.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

	private final OrderJpaRepository orderJpaRepository;

	public Order save(Order order) {
		return this.orderJpaRepository.save(order);
	}
}
