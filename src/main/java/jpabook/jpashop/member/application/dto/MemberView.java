package jpabook.jpashop.member.application.dto;

import jpabook.jpashop.member.domain.Member;

public record MemberView(Long id, String username, String email, String city, String street, String zipcode) {

	public static MemberView from(Member member) {
		return new MemberView(member.getId(), member.getUsername(), member.getEmail(),
				member.getAddress().getCity(), member.getAddress().getStreet(), member.getAddress().getZipcode());
	}
}
