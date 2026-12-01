package com.company.board;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/account")
class AccountController {
    private final UserRepository users;
    private final PasswordEncoder passwords;

    AccountController(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    record ProfileInput(@NotBlank @Size(max=100) String displayName) {}
    record PasswordInput(@NotBlank @Size(max=200) String currentPassword,
                         @NotBlank @Size(min=10, max=72) String newPassword) {}

    private BoardUser current(Principal principal) {
        return users.findByUsername(principal.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @PutMapping("/profile")
    @Transactional
    UserView updateProfile(@Valid @RequestBody ProfileInput body, Principal principal) {
        BoardUser member = current(principal);
        member.displayName = body.displayName().trim();
        return UserView.from(member);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void updatePassword(@Valid @RequestBody PasswordInput body, Principal principal) {
        BoardUser member = current(principal);
        if (!passwords.matches(body.currentPassword(), member.passwordHash))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호가 일치하지 않습니다.");
        if (body.newPassword().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.");
        member.passwordHash = passwords.encode(body.newPassword());
    }
}
