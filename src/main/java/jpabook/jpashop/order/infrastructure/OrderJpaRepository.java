package jpabook.jpashop.order.infrastructure;

import jpabook.jpashop.order.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderJpaRepository extends JpaRepository<Order, Long> {
}
