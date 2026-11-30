package jpabook.jpashop.member.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA Reflection, non address member
@AllArgsConstructor(access = AccessLevel.PRIVATE) // member method of()
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Address {

	private String city;
	private String street;
	private String zipcode;

	public static Address of(String city, String street, String zipcode) {
		return new Address(city, street, zipcode);
	}
}
