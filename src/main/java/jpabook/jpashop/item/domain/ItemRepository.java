package jpabook.jpashop.item.domain;

import lombok.NonNull;

import java.util.List;
import java.util.Optional;

public interface ItemRepository {
	public Item save(@NonNull Item item);

	public Optional<Item> findById(@NonNull Long id);

	public List<Item> findAll();

	public void deleteById(@NonNull Long id);

	public void deleteAll();
}
