package com.company.board;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    AuthController(AuthenticationManager authenticationManager, UserRepository users) { this.authenticationManager = authenticationManager; this.users = users; }
    record LoginRequest(@NotBlank @Size(max=80) String username, @NotBlank @Size(max=200) String password) {}
    @GetMapping("/csrf") void csrf(CsrfToken token) { token.getToken(); }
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
