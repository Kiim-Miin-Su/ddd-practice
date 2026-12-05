package jpabook.jpashop.member.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record MemberAddressResponse(String city, String street, String zipcode) {

	public static MemberAddressResponse of(@NotBlank String city, @NotBlank String street, @NotBlank String zipcode) {
		return new MemberAddressResponse(city, street, zipcode);
	}
}
