package com.notfound.member.auth.infrastructure.web.dto.response;

import com.notfound.member.auth.domain.Member;
import com.notfound.member.auth.domain.MemberRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SignUpResponse {
    private Long id;
    private String email;
    private String nickname;
    private MemberRole role;

    public static SignUpResponse from(Member member) {
        return new SignUpResponse(member.getId(), member.getEmail(), member.getNickname(), member.getRole());
    }
}
