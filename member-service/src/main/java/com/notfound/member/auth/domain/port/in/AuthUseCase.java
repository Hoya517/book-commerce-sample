package com.notfound.member.auth.domain.port.in;

import com.notfound.member.auth.domain.Member;

public interface AuthUseCase {
    String signIn(String email, String password);
    Member signUp(String email, String password, String nickname);
}
