package jpabook.jpashop.item.application;

import jpabook.jpashop.item.application.dto.ItemView;
import jpabook.jpashop.item.domain.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ItemService {

	private final ItemRepository itemRepository;

	@Transactional(readOnly = true)
	public List<ItemView> findAll() {

		List<ItemView> items = new ArrayList<>();

		this.itemRepository.findAll().forEach(item -> items.add(ItemView.from(item)));

		return items;

	} // end of findAll();

}
