package jpabook.jpashop.item.infra;

import jpabook.jpashop.item.domain.Item;
import jpabook.jpashop.item.domain.ItemRepository;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ItemRepositoryImpl implements ItemRepository {

	private final ItemJpaRepository itemRepository;

	@Override
	public Item save(@NonNull Item item) {
		return this.itemRepository.save(item);
	}

	@Override
	public Optional<Item> findById(@NonNull Long id) {
		return this.itemRepository.findById(id);
	}

	@Override
	public void deleteById(@NonNull Long id) {
		this.itemRepository.deleteById(id);
	}

	@Override
	public List<Item> findAll() {
		return this.itemRepository.findAll();
	}

	@Override
	public void deleteAll() {
		this.itemRepository.deleteAll();
	}
}
