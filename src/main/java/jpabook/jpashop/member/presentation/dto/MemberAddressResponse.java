package jpabook.jpashop.member.presentation.dto;

public record MemberAddressResponse(String city, String street, String zipcode) {

	public static MemberAddressResponse of(String city, String street, String zipcode) {
		if (city == null) return null;
		return new MemberAddressResponse(city, street, zipcode);
	}
}
