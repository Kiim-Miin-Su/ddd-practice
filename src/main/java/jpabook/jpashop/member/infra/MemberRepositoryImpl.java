package jpabook.jpashop.member.infra;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceContext;
import jpabook.jpashop.member.domain.Member;
import jpabook.jpashop.member.domain.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@Slf4j
public class MemberRepositoryImpl implements MemberRepository { // MemberRepository 구현

	@PersistenceContext
	private final EntityManager em;

	private final MemberJpaRepository memberJpaRepository; // MemberJpaRepository로 구현: 나중에 갈아낄 수 있음.

	@Override
	public Member register(Member member) {
		return this.memberJpaRepository.save(member);
	}

	@Override
	public Optional<Member> findById(Long id) {
		return this.memberJpaRepository.findById(id);
	}

	@Override
	public List<Member> findAll() {

		return this.memberJpaRepository.findAll();
	}

	@Override
	@Transactional
	public void deleteById(Long id) throws EntityNotFoundException {
		Member foundMember = this.memberJpaRepository.findById(id)
				.orElseThrow(() -> new EntityNotFoundException("member not found"));

		this.memberJpaRepository.deleteById(id);
		log.info("%s was deleted".formatted(foundMember.getUsername()));
	}

	@Override
	public Optional<Member> findByUsername(String username) {

		return this.memberJpaRepository.findByUsername(username);
		/*

		return this.em.createQuery("select m from Member m where m.username = :username", Member.class)
				.setParameter("username", username)
				.getResultList().stream().findFirst();
		 */

	}

	@Override
	public Optional<Member> findByEmail(String email) {
		return this.memberJpaRepository.findByEmail(email);
	}

	@Override
	public boolean existsByUsername(String username) {
		return this.memberJpaRepository.existsByUsername(username);
	}

	@Override
	public boolean existsByEmail(String email) {
		return this.memberJpaRepository.existsByEmail(email);
	}

	@Override
	public void deleteAll() {
		this.memberJpaRepository.deleteAll();
	}

}
