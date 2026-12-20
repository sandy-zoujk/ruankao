package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.sandy.ruankao.config.UserBootstrapRunner;
import com.sandy.ruankao.entity.SysUser;
import com.sandy.ruankao.mapper.SysUserMapper;
import com.sandy.ruankao.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:account_security;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountSecurityTest {
  @Autowired AuthService auth;
  @Autowired SysUserMapper users;
  @Autowired UserBootstrapRunner startup;
  @Autowired JdbcTemplate jdbc;
  @Autowired MockMvc mvc;
  private static final String PASSWORD = "StudyRecord7!";

  @Test
  void reservedNameAndRestartCannotGrantAdmin() {
    assertThrows(IllegalArgumentException.class, () -> auth.register("AdMiN", PASSWORD, "用户"));
    assertThrows(IllegalArgumentException.class, () -> auth.register("weak", "abcdefghijk", "用户"));
    SysUser user = auth.register("reserved", PASSWORD, "用户");
    assertEquals("USER", user.getRole());
    jdbc.update("UPDATE sys_user SET username='admin' WHERE id=?", user.getId());
    startup.run(null);
    assertEquals("USER", users.findById(user.getId()).getRole());
    jdbc.update("UPDATE sys_user SET username='reserved' WHERE id=?", user.getId());
  }

  @Test
  void failedAttemptsCommitAcrossRequestsAndExpire() {
    String name = "attempt_lock";
    Long id = auth.register(name, PASSWORD, "用户").getId();
    for (int i = 0; i < 5; i++) {
      assertThrows(IllegalArgumentException.class, () -> auth.login(name, "wrong"));
    }
    assertEquals(5, users.findById(id).getFailedAttempts());
    assertNull(users.findById(id).getPasswordHash());
    assertNotNull(users.findById(id).getLockedUntil());
    assertThrows(IllegalArgumentException.class, () -> auth.login(name, PASSWORD));
    jdbc.update("UPDATE sys_user SET locked_until=? WHERE id=?", java.time.LocalDateTime.now().minusMinutes(1), id);
    assertNotNull(auth.login(name, PASSWORD).get("token"));
    assertEquals(0, users.findById(id).getFailedAttempts());
    assertNull(users.findById(id).getLockedUntil());
  }

  @Test
  void logoutInvalidatesOutstandingTokensAndAllowsNewLogin() throws Exception {
    String name = "session_end";
    auth.register(name, PASSWORD, "用户");
    String bearer = "Bearer " + auth.login(name, PASSWORD).get("token");
    mvc.perform(post("/auth/logout").header("Authorization", bearer))
        .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"));
    mvc.perform(get("/auth/me").header("Authorization", bearer)).andExpect(status().isUnauthorized());
    String token = (String) auth.login(name, PASSWORD).get("token");
    assertNotNull(auth.authenticateToken(token));
  }
}
