package com.company.board;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"app.admin.password=testing-password", "spring.datasource.url=jdbc:h2:mem:registerdb;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@Transactional
class RegistrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    private static final String VALID = "{\"username\":\"new-user\",\"password\":\"valid-password\",\"displayName\":\"새 사용자\",\"role\":\"ADMIN\"}";

    @Test void registrationRequiresCsrf() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isForbidden());
    }
    @Test void registrationCreatesOnlyAnOrdinaryUserAndHashesPassword() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"))
            .andExpect(jsonPath("$.password").doesNotExist());
        BoardUser user=users.findByUsername("new-user").orElseThrow();
        assertThat(user.role).isEqualTo("USER");
        assertThat(user.passwordHash).isNotEqualTo("valid-password");
        assertThat(encoder.matches("valid-password",user.passwordHash)).isTrue();
    }
    @Test void rejectsDuplicateAndInvalidRegistrations() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"bad name\",\"password\":\"short\",\"displayName\":\" \"}"))
            .andExpect(status().isBadRequest());
    }
    @Test void rejectsPasswordAboveBcryptByteLimit() throws Exception {
        String longUtf8Password="가".repeat(25);
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"validname\",\"password\":\""+longUtf8Password+"\",\"displayName\":\"사용자\"}"))
            .andExpect(status().isBadRequest());
    }
    @Test void registeredUserCanLoginAndLogoutInvalidatesSession() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isCreated());
        var response = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"new-user\",\"password\":\"valid-password\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER")).andReturn();
        MockHttpSession session=(MockHttpSession) response.getRequest().getSession(false);
        assertThat(session).isNotNull();
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        assertThat(session.isInvalid()).isTrue();
    }
}
