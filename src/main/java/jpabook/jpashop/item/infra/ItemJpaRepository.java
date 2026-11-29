package jpabook.jpashop.item.infra;

import jpabook.jpashop.item.domain.Item;
import lombok.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ItemJpaRepository extends JpaRepository<Item, Long> {

	public void deleteById(@NonNull Long id);

	public void deleteAll();
}
