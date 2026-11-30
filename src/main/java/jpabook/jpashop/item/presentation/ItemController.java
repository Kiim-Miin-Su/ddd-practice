package jpabook.jpashop.item.presentation;

import jpabook.jpashop.common.response.ApiResponse;
import jpabook.jpashop.item.application.ItemService;
import jpabook.jpashop.item.presentation.dto.ItemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/item")
@RequiredArgsConstructor
public class ItemController {

	private final ItemService itemService;

	@GetMapping
	public ResponseEntity<ApiResponse<List<ItemResponse>>> findAll() {
		List<ItemResponse> responses = new ArrayList<>();
		this.itemService.findAll().forEach(item -> responses.add(ItemResponse.from(item)));

		return ResponseEntity.ok(ApiResponse.ok(responses));
	}
}
