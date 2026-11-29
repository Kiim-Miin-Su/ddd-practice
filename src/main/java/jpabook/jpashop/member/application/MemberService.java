package jpabook.jpashop.member.application;

import jpabook.jpashop.member.application.dto.MemberView;
import jpabook.jpashop.member.application.dto.SignupCommand;
import jpabook.jpashop.member.domain.Member;
import jpabook.jpashop.member.domain.MemberRepository;
import jpabook.jpashop.member.domain.exception.DuplicatedEmail;
import jpabook.jpashop.member.domain.exception.DuplicatedUsername;
import jpabook.jpashop.member.domain.exception.MemberErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor // final인 객체만 매개변수로 받는 생성자 자동 생성
public class MemberService {

	private final MemberRepository memberRepository;
	private final PasswordEncoder passwordEncoder;

	@Transactional
	public MemberView signup(SignupCommand command) {
		if (this.memberRepository.existsByUsername(command.username()))
			throw new DuplicatedUsername("%s: %s".formatted(MemberErrorCode.DUPLICATED_USERNAME.getMessage(), command.username()));
		if (this.memberRepository.existsByEmail(command.email()))
			throw new DuplicatedEmail("%s: %s".formatted(MemberErrorCode.DUPLICATED_EMAIL.getMessage(), command.email()));

		String passwordHash = this.passwordEncoder.encode(command.password());

		return MemberView.from(this.memberRepository.register(command.toEntity(passwordHash)));
	}

	@Transactional(readOnly = true) // readOnly일 경우 최적화 가능
	public List<MemberView> findAll() {
		List<Member> members = this.memberRepository.findAll();
		List<MemberView> memberViews = new ArrayList<>();

		for (Member member : members) {
			memberViews.add(MemberView.from(member));
		}

		return memberViews;
	}

	@Transactional
	public void updateMemberUsername(Long memberId, String username) {
		if (this.memberRepository.existsByUsername(username))
			throw new DuplicatedUsername("username %s is already exists".formatted(username));

		Member member = this.memberRepository.findById(memberId)
				.orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId));

		member.changeUsername(username); // save method가 없어도 트랜잭션 커밋 -> 영속성 컨텍스트의 스냅샷 비교 후 UPDATE 쿼리 자동 실행
	}

	@Transactional
	public MemberView findUser(Long memberId) {
		return MemberView.from(this.memberRepository.findById(memberId).orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId)));
	}
}
