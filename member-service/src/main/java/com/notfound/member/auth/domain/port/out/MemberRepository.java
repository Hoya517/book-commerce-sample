package com.notfound.member.auth.domain.port.out;

import com.notfound.member.auth.domain.Member;

import java.util.Optional;

public interface MemberRepository {
    Optional<Member> findByEmail(String email);
    Member save(Member member);
}
