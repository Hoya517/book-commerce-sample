package com.notfound.member.auth.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class Member {
    private Long id;
    private String email;
    private String password;
    private String nickname;
    private MemberRole role;

    public Member withEncodedPassword(String encodedPassword) {
        return new Member(this.id, this.email, encodedPassword, this.nickname, this.role);
    }
}
