package jpabook.jpashop.member;

import jpabook.jpashop.member.application.MemberService;
import jpabook.jpashop.member.application.dto.MemberView;
import jpabook.jpashop.member.domain.MemberRepository;
import jpabook.jpashop.member.domain.exception.DuplicatedEmail;
import jpabook.jpashop.member.domain.exception.DuplicatedUsername;
import jpabook.jpashop.member.presentation.dto.SignupRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest // 기본이 메모리 DB 사용
public class MemberRepositoryTest {

	@Autowired
	private MemberRepository memberRepository;

	@Autowired
	private MemberService memberService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@AfterEach
	public void cleanUp() {
		this.memberRepository.deleteAll();
	}

	@Test
	@Transactional
	public void 회원가입() {
		// given
		SignupRequest request = new SignupRequest("memberA", "12345", "kms545487@gmail.com", "Seoul", "Wangsibni", "54321");

		// when
		MemberView member = this.memberService.signup(request.toCommand());

		// then
		Assertions.assertEquals("memberA", member.username());
		Assertions.assertEquals("Seoul", member.city());
		Assertions.assertTrue(this.passwordEncoder.matches("12345", this.memberRepository.findByUsername("memberA").get().getPassword()));
	}

	@Test
	@Transactional
	public void 중복_이름_회원가입_예외() throws DuplicatedUsername {
		// given
		SignupRequest request1 = new SignupRequest("Sara", "12345", "test1@gmail.com", "Seoul", "Wangsibni", "54321");
		SignupRequest request2 = new SignupRequest("Sara", "09876", "test2@gmail.com", "Gwanju", "Hakdong", "54321");

		// when
		MemberView member1 = this.memberService.signup(request1.toCommand());

		// then
		Assertions.assertEquals("Sara", member1.username());
		Assertions.assertThrows(DuplicatedUsername.class, () -> this.memberService.signup(request2.toCommand()));
		Assertions.assertTrue(this.memberRepository.existsByUsername("Sara"));
		Assertions.assertFalse(this.memberRepository.existsByUsername("leet-cat"));
	}

	@Test
	@Transactional
	public void 중복_이메일_회원가입_예외() throws Exception {
		// given
		SignupRequest request1 = new SignupRequest("minsu", "12345", "test@gmail.com", "Seoul", "Wangsibni", "54321");
		SignupRequest request2 = new SignupRequest("kiim", "09876", "test@gmail.com", "Gwanju", "Hakdong", "54321");

		// when
		MemberView member1 = this.memberService.signup(request1.toCommand());

		// then
		Assertions.assertEquals("test@gmail.com", member1.email());
		Assertions.assertThrows(DuplicatedEmail.class, () -> this.memberService.signup(request2.toCommand()));
		Assertions.assertTrue(this.memberRepository.existsByEmail("test@gmail.com"));
		Assertions.assertFalse(this.memberRepository.existsByEmail("leet-cat@gmail.com"));
	}

	@Test
	public void 회원가입_유저이름_변경() throws Exception {
		// given
		SignupRequest request = new SignupRequest("kiim", "123456", "kms545487@gmail.com", "Seoul", "Wangsibni", "54321");
		MemberView member = this.memberService.signup(request.toCommand());

		// when
		this.memberService.updateMemberUsername(member.id(), "minsu");

		// then
		Assertions.assertEquals("minsu", this.memberService.findUser(member.id()).username());
		Assertions.assertTrue(this.memberRepository.existsByUsername("minsu"));

	}
}
