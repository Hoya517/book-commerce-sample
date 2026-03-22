package com.notfound.member.auth.infrastructure.web.controller;

import com.notfound.member.auth.domain.Member;
import com.notfound.member.auth.domain.port.in.AuthUseCase;
import com.notfound.member.auth.infrastructure.web.dto.request.SignInRequest;
import com.notfound.member.auth.infrastructure.web.dto.request.SignUpRequest;
import com.notfound.member.auth.infrastructure.web.dto.response.SignInResponse;
import com.notfound.member.auth.infrastructure.web.dto.response.SignUpResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthUseCase authUseCase;

    @PostMapping("/signIn")
    public ResponseEntity<SignInResponse> signIn(@RequestBody SignInRequest request) {
        String token = authUseCase.signIn(request.getEmail(), request.getPassword());
        return ResponseEntity.ok(new SignInResponse(token));
    }

    @PostMapping("/signUp")
    public ResponseEntity<SignUpResponse> signUp(@RequestBody SignUpRequest request) {
        Member member = authUseCase.signUp(request.getEmail(), request.getPassword(), request.getNickname());
        return ResponseEntity.ok(SignUpResponse.from(member));
    }
}
