package com.company.board;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.nio.charset.StandardCharsets;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    AuthController(AuthenticationManager authenticationManager, UserRepository users, PasswordEncoder encoder) { this.authenticationManager = authenticationManager; this.users = users; this.encoder = encoder; }
    record LoginRequest(@NotBlank @Size(max=80) String username, @NotBlank @Size(max=200) String password) {}
    record RegistrationRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9._-]{3,80}") String username,
        @NotBlank @Size(min=10,max=72) String password, @NotBlank @Size(max=100) String displayName) {}
    @GetMapping("/csrf") void csrf(CsrfToken token) { token.getToken(); }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) UserView register(@Valid @RequestBody RegistrationRequest body) {
        if (body.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.");
        if (users.findByUsername(body.username()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
        BoardUser user = new BoardUser(); user.username = body.username(); user.displayName = body.displayName().trim();
        user.passwordHash = encoder.encode(body.password()); user.role = "USER";
        try { return UserView.from(users.saveAndFlush(user)); }
        catch (DataIntegrityViolationException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다."); }
    }
    @PostMapping("/login") UserView login(@Valid @RequestBody LoginRequest body, HttpServletRequest req, HttpServletResponse res) {
        Authentication auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(body.username(), body.password()));
        if (req.getSession(false) != null) req.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext(); context.setAuthentication(auth); SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, req, res);
        return UserView.from(users.findByUsername(auth.getName()).orElseThrow());
    }
    @GetMapping("/me") UserView me(Principal principal) { return UserView.from(users.findByUsername(principal.getName()).orElseThrow()); }
    @PostMapping("/logout") void logout(HttpServletRequest request) {
        var session = request.getSession(false); if (session != null) session.invalidate(); SecurityContextHolder.clearContext();
    }
}
record UserView(Long id, String username, String displayName, String role) {
    static UserView from(BoardUser u) { return new UserView(u.id, u.username, u.displayName, u.role); }
}
