package com.notfound.member.auth.infrastructure.persistence.adapter;

import com.notfound.member.auth.domain.Member;
import com.notfound.member.auth.domain.port.out.MemberRepository;
import com.notfound.member.auth.infrastructure.persistence.entity.MemberJpaEntity;
import com.notfound.member.auth.infrastructure.persistence.repository.MemberJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class MemberRepositoryAdapter implements MemberRepository {

    private final MemberJpaRepository jpaRepository;

    @Override
    public Optional<Member> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(MemberJpaEntity::toDomain);
    }

    @Override
    public Member save(Member member) {
        return jpaRepository.save(MemberJpaEntity.fromDomain(member)).toDomain();
    }
}
