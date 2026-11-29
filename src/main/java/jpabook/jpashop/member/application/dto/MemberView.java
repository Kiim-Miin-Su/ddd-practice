package jpabook.jpashop.member.application.dto;

import jpabook.jpashop.member.domain.Member;

public record MemberView(String username, String email, String city, String street, String zipcode) {

	public static MemberView from(Member member) {
		return new MemberView(member.getUsername(), member.getEmail(),
				member.getAddress().getCity(), member.getAddress().getStreet(), member.getAddress().getZipcode());
	}
}
