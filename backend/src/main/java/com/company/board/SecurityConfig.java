package com.company.board;

import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService userDetailsService(UserRepository users) {
        return username -> {
            BoardUser user = users.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException("User not found"));
            return User.withUsername(user.username).password(user.passwordHash).roles(user.role).build();
        };
    }
    @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception { return configuration.getAuthenticationManager(); }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokens.setCookiePath("/");
        http.csrf(csrf -> csrf.csrfTokenRepository(tokens).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(auth -> auth.requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/csrf").permitAll().anyRequest().authenticated())
            .exceptionHandling(errors -> errors.authenticationEntryPoint((req,res,ex) -> jsonError(res, 401, "로그인이 필요합니다."))
                .accessDeniedHandler((req,res,ex) -> jsonError(res, 403, "접근 권한이 없습니다.")))
            .formLogin(form -> form.disable()).httpBasic(basic -> basic.disable()).logout(logout -> logout.disable());
        return http.build();
    }
    private static void jsonError(jakarta.servlet.http.HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status); res.setContentType(MediaType.APPLICATION_JSON_VALUE); res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
    }
    @Bean CommandLineRunner bootstrapAdmin(UserRepository users, PasswordEncoder encoder,
            @Value("${app.admin.username}") String username, @Value("${app.admin.password}") String password) {
        return args -> {
            if (users.count() == 0) {
                if (password == null || password.length() < 10) throw new IllegalStateException("Set BOARD_ADMIN_PASSWORD to at least 10 characters before the first start.");
                BoardUser admin = new BoardUser(); admin.username = username; admin.displayName = "관리자";
                admin.passwordHash = encoder.encode(password); admin.role = "ADMIN"; users.save(admin);
            }
        };
    }
}
