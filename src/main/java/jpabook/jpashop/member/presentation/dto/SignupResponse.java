package jpabook.jpashop.member.presentation.dto;

import jpabook.jpashop.member.application.dto.MemberView;

public record SignupResponse(
		Long id,
		String username,
		String email,
		MemberAddressResponse memberAddressResponse
) {
	public static SignupResponse from(MemberView memberView) {
		return new SignupResponse(memberView.id(), memberView.username(), memberView.email(),
				MemberAddressResponse.of(memberView.city(), memberView.street(), memberView.zipcode()));
	}
}
