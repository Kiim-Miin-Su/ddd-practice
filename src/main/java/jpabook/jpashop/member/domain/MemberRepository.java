package jpabook.jpashop.member.domain;

import java.util.List;
import java.util.Optional;

public interface MemberRepository {

	public Member register(Member member);

	public Optional<Member> findById(Long id);

	public List<Member> findAll();

	public void deleteById(Long id);

	public Optional<Member> findByEmail(String email);

	public Optional<Member> findByUsername(String username);

	public boolean existsByUsername(String username);

	public boolean existsByEmail(String email);

	public void deleteAll();

}
