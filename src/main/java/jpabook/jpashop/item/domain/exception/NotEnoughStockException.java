package jpabook.jpashop.item.domain.exception;

import jpabook.jpashop.common.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NotEnoughStockException extends RuntimeException {

	private final ErrorCode errorCode;

	public NotEnoughStockException(String message) {
		super(message);
		this.errorCode = ErrorCode.INVALID_INPUT;
	}

	public NotEnoughStockException() {
		super(ErrorCode.INVALID_INPUT.getMessage());
		this.errorCode = ErrorCode.INVALID_INPUT;
	}


}
