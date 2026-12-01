package com.company.board;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/users")
class AdminController {
    private final UserRepository users; private final PasswordEncoder encoder;
    AdminController(UserRepository users, PasswordEncoder encoder) { this.users=users; this.encoder=encoder; }
    record UserInput(@NotBlank @Pattern(regexp="[A-Za-z0-9._-]{3,80}") String username,
                     @NotBlank @Size(min=10,max=200) String password, @NotBlank @Size(max=100) String displayName,
                     @Pattern(regexp="USER|ADMIN") @NotNull String role) {}
    record RoleInput(@Pattern(regexp="USER|ADMIN") @NotNull String role) {}
    private void admin(Principal principal) {
        BoardUser actor=users.findByUsername(principal.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!"ADMIN".equals(actor.role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"관리자 권한이 필요합니다.");
    }
    @GetMapping List<UserView> list(Principal principal) { admin(principal); return users.findAll().stream().map(UserView::from).toList(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional UserView create(@Valid @RequestBody UserInput body,Principal principal) {
        admin(principal); if (users.findByUsername(body.username()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"이미 사용 중인 아이디입니다.");
        BoardUser user=new BoardUser(); user.username=body.username(); user.displayName=body.displayName().trim(); user.passwordHash=encoder.encode(body.password()); user.role=body.role(); return UserView.from(users.save(user));
    }
    @PutMapping("/{id}/role") @Transactional UserView role(@PathVariable Long id,@Valid @RequestBody RoleInput body,Principal principal) {
        admin(principal); BoardUser user=users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if ("ADMIN".equals(user.role) && "USER".equals(body.role()) && users.countByRole("ADMIN")<=1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"마지막 관리자의 권한은 변경할 수 없습니다.");
        user.role=body.role(); return UserView.from(user);
    }
}
