package com.company.board;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"app.admin.password=testing-password", "spring.datasource.url=jdbc:h2:mem:accountdb;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@Transactional
class AccountControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    @BeforeEach void createMember() {
        BoardUser member = new BoardUser();
        member.username="member-profile"; member.displayName="구성원";
        member.passwordHash=encoder.encode("initial-password"); member.role="USER";
        users.saveAndFlush(member);
    }

    @Test void accountChangesRequireAuthenticationAndCsrf() throws Exception {
        mvc.perform(put("/api/account/profile").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"displayName\":\"새 이름\"}")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/account/profile").with(user("member-profile")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"displayName\":\"새 이름\"}")).andExpect(status().isForbidden());
    }

    @Test void memberCanChangeOnlyTheirOwnDisplayName() throws Exception {
        mvc.perform(put("/api/account/profile").with(user("member-profile")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"displayName\":\" 새 이름 \",\"username\":\"admin\",\"role\":\"ADMIN\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.displayName").value("새 이름"))
            .andExpect(jsonPath("$.username").value("member-profile")).andExpect(jsonPath("$.role").value("USER"));
        assertThat(users.findByUsername("member-profile").orElseThrow().displayName).isEqualTo("새 이름");
        mvc.perform(put("/api/account/profile").with(user("member-profile")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"displayName\":\"  \"}")).andExpect(status().isBadRequest());
    }

    @Test void passwordChangeRequiresCorrectCurrentPassword() throws Exception {
        mvc.perform(put("/api/account/password").with(user("member-profile")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"currentPassword\":\"wrong-password\",\"newPassword\":\"updated-password\"}"))
            .andExpect(status().isBadRequest());
        assertThat(encoder.matches("initial-password",users.findByUsername("member-profile").orElseThrow().passwordHash)).isTrue();
    }

    @Test void passwordChangeStoresOnlyHashedNewPassword() throws Exception {
        mvc.perform(put("/api/account/password").with(user("member-profile")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"currentPassword\":\"initial-password\",\"newPassword\":\"updated-password\"}"))
            .andExpect(status().isNoContent());
        String hash=users.findByUsername("member-profile").orElseThrow().passwordHash;
        assertThat(hash).isNotEqualTo("updated-password");
        assertThat(encoder.matches("updated-password",hash)).isTrue();
        assertThat(encoder.matches("initial-password",hash)).isFalse();
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"member-profile\",\"password\":\"initial-password\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"member-profile\",\"password\":\"updated-password\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER"));
    }

    @Test void passwordChangeRejectsWeakOrOversizedPassword() throws Exception {
        mvc.perform(put("/api/account/password").with(user("member-profile")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"currentPassword\":\"initial-password\",\"newPassword\":\"short\"}"))
            .andExpect(status().isBadRequest());
        String oversized="가".repeat(25);
        mvc.perform(put("/api/account/password").with(user("member-profile")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"currentPassword\":\"initial-password\",\"newPassword\":\""+oversized+"\"}"))
            .andExpect(status().isBadRequest());
    }
}
