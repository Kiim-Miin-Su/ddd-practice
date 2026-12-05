package jpabook.jpashop.member.presentation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jpabook.jpashop.member.application.dto.SignupCommand;
import org.hibernate.validator.constraints.Length;

public record SignupRequest(
		@NotBlank
		String username,

		@NotBlank
		@Length(min = 4)
		String password,

		@NotBlank
		@Email
		String email,

		@NotBlank
		String city,
		@NotBlank
		String street,
		@NotBlank
		String zipcode
) {
	public SignupCommand toCommand() {
		return new SignupCommand(username, password, email, city, street, zipcode);
	}
}
