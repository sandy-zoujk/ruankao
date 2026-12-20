package com.sandy.ruankao.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sandy.ruankao.entity.SysUser;
import com.sandy.ruankao.mapper.SysUserMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户注册、登录及 JWT 身份认证服务。
 *
 * @author zoujunke
 */
@Service
public class AuthService {
  private static final int MIN_PASSWORD_LENGTH = 10;
  private static final int MAX_PASSWORD_LENGTH = 50;
  private static final int MAX_BCRYPT_BYTES = 72;
  private static final int MIN_PASSWORD_CATEGORIES = 3;
  private static final Logger log = LoggerFactory.getLogger(AuthService.class);
  private final SysUserMapper userMapper;
  private final JwtTokenService jwtTokenService;
  private final UserDataService userDataService;
  private final String adminUsername;
  /** BCrypt 会为每个密码自动生成盐值，数据库中只保存不可逆的密码摘要。 */
  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  public AuthService(
      SysUserMapper userMapper,
      JwtTokenService jwtTokenService,
      UserDataService userDataService,
      @Value("${app.admin.username:admin}") String adminUsername) {
    this.userMapper = userMapper;
    this.jwtTokenService = jwtTokenService;
    this.userDataService = userDataService;
    this.adminUsername = adminUsername.trim();
  }

  @Transactional(rollbackFor = Exception.class)
  public SysUser register(String username, String password, String nickname) {
    // 去掉用户名两端空格后再查重，避免同一用户名产生视觉重复账号。
    String normalized = username.trim();
    validatePassword(password);
    if (normalized.equalsIgnoreCase(adminUsername) || userMapper.findByUsername(normalized) != null) {
      throw new IllegalArgumentException("该用户名不可用，请更换用户名");
    }
    SysUser user = new SysUser();
    user.setUsername(normalized);
    user.setPasswordHash(passwordEncoder.encode(password));
    user.setNickname(nickname.trim());
    user.setRole(SysUser.ROLE_USER);
    user.setEnabled(true);
    user.setTokenVersion(0);
    userMapper.insert(user);
    userDataService.provision(user.getId(), false);
    log.info("用户注册成功 userId={} role={}", user.getId(), user.getRole());
    return user;
  }

  private static final int FAILURE_LIMIT = 5;
  private static final int LOCK_MINUTES = 15;
  private final String dummyHash = passwordEncoder.encode(java.util.UUID.randomUUID().toString());

  private static final class CredentialFailureException extends IllegalArgumentException {
    CredentialFailureException(String message) { super(message); }
  }

  private enum PasswordCategory {
    /** 小写字母 */
    LOWER_CASE,
    /** 大写字母 */
    UPPER_CASE,
    /** 十进制数字 */
    DIGIT,
    /** 其余非空白字符 */
    OTHER
  }

  private static PasswordCategory categoryOf(int codePoint) {
    switch (Character.getType(codePoint)) {
      case Character.LOWERCASE_LETTER:
        return PasswordCategory.LOWER_CASE;
      case Character.UPPERCASE_LETTER:
        return PasswordCategory.UPPER_CASE;
      case Character.DECIMAL_DIGIT_NUMBER:
        return PasswordCategory.DIGIT;
      default:
        return PasswordCategory.OTHER;
    }
  }

  private static boolean validPasswordLength(String password) {
    // BCrypt 按字节限制输入，多字节字符还需单独检查编码长度。
    return password.length() >= MIN_PASSWORD_LENGTH
        && password.length() <= MAX_PASSWORD_LENGTH
        && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BCRYPT_BYTES;
  }

  private static boolean containsWhitespace(String password) {
    return password.codePoints().anyMatch(ch -> Character.isWhitespace(ch) || Character.isSpaceChar(ch));
  }

  private static void validatePassword(String password) {
    if (password == null || !validPasswordLength(password) || containsWhitespace(password)
        || password.codePoints().mapToObj(AuthService::categoryOf).distinct().count() < MIN_PASSWORD_CATEGORIES) {
      throw new IllegalArgumentException("密码须为10至50位，至少包含大写、小写、数字、其他字符中的三类，不含空白且不超过72字节");
    }
  }

  /** 失败次数与锁定时间必须提交，不能随鉴别失败异常回滚。 */
  @Transactional(rollbackFor = Exception.class, noRollbackFor = CredentialFailureException.class)
  public Map<String, Object> login(String username, String password) {
    SysUser user = userMapper.lockByUsername(username.trim());
    verifyPassword(user, password, "用户名或密码错误");
    UserSession session = toSession(user);
    String token =
        jwtTokenService.createToken(
            user.getId(),
            user.getUsername(),
            user.getNickname(),
            user.getRole(),
            user.getTokenVersion());
    log.info("登录成功 userId={}", user.getId());
    return sessionResult(token, session);
  }

  public boolean isValid(String token) {
    return authenticateToken(token) != null;
  }

  public UserSession getSession(String token) {
    return authenticateToken(token);
  }

  public UserSession authenticateToken(String token) {
    JwtTokenService.JwtUser jwtUser = jwtTokenService.parseToken(token);
    if (jwtUser == null) {
      return null;
    }
    log.debug("校验用户会话 userId={}", jwtUser.getUserId());

    // 账号状态和令牌版本以数据库为准，使停用账号、修改密码能够立即让旧 JWT 失效。
    SysUser user = userMapper.findById(jwtUser.getUserId());
    if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
      return null;
    }
    if (!Objects.equals(user.getTokenVersion(), jwtUser.getTokenVersion())) {
      return null;
    }
    return toSession(user);
  }

  private void verifyPassword(SysUser user, String password, String message) {
    LocalDateTime now = LocalDateTime.now();
    if (user == null) {
      passwordEncoder.matches(password, dummyHash);
      log.warn("登录失败 reason=凭证不匹配");
      throw new CredentialFailureException(message);
    }
    if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
      log.warn("登录失败 reason=暂时锁定 userId={}", user.getId());
      throw new CredentialFailureException("尝试次数过多，请稍后重试");
    }
    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
      int attempts = user.getLockedUntil() == null ? user.getFailedAttempts() + 1 : 1;
      boolean locked = attempts >= FAILURE_LIMIT;
      userMapper.recordFailures(user.getId(), attempts, locked ? now.plusMinutes(LOCK_MINUTES) : null);
      log.warn("登录失败 userId={} attempts={} locked={}", user.getId(), attempts, locked);
      throw new CredentialFailureException(message);
    }
    if (!Boolean.TRUE.equals(user.getEnabled())) {
      log.warn("登录失败 reason=账号停用 userId={}", user.getId());
      throw new CredentialFailureException("账号已停用，请联系管理员");
    }
    if (user.getFailedAttempts() > 0) {
      userMapper.recordFailures(user.getId(), 0, null);
    }
  }

  public void logout(UserSession session) {
    userMapper.revokeSessions(session.getUserId(), session.getTokenVersion());
    log.info("退出登录 userId={}", session.getUserId());
  }

  @Transactional(rollbackFor = Exception.class, noRollbackFor = CredentialFailureException.class)
  public void changePassword(Long userId, String oldPassword, String newPassword) {
    SysUser user = userMapper.lockById(userId);
    verifyPassword(user, oldPassword, "当前密码不正确");
    validatePassword(newPassword);
    if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
      throw new IllegalArgumentException("新密码不能与当前密码相同");
    }
    userMapper.updatePassword(userId, passwordEncoder.encode(newPassword));
    log.info("密码修改成功 userId={}", userId);
  }

  public Map<String, Object> sessionResult(String token, UserSession session) {
    Map<String, Object> result = profileResult(session);
    result.put("token", token);
    result.put("expiresIn", jwtTokenService.getExpirationSeconds());
    return result;
  }

  public Map<String, Object> profileResult(UserSession session) {
    Map<String, Object> result = new LinkedHashMap<String, Object>();
    result.put("userId", session.getUserId());
    result.put("username", session.getUsername());
    result.put("nickname", session.getNickname());
    result.put("role", session.getRole());
    boolean admin = SysUser.ROLE_ADMIN.equals(session.getRole());
    result.put("roleLabel", admin ? "管理员" : "普通用户");
    result.put("permissionSummary", admin ? "全部权限" : "学习权限");
    result.put("enabled", session.getEnabled());
    return result;
  }

  private UserSession toSession(SysUser user) {
    return new UserSession(
        user.getId(),
        user.getUsername(),
        user.getNickname(),
        user.getRole(),
        user.getEnabled(),
        user.getTokenVersion());
  }

  /**
   * 登录后的最小用户会话信息。
   *
   * @author zoujunke
   */
  public static class UserSession {
    private final Long userId;
    private final String username;
    private final String nickname;
    private final String role;
    private final Boolean enabled;
    private final Integer tokenVersion;

    public UserSession(
        Long userId,
        String username,
        String nickname,
        String role,
        Boolean enabled,
        Integer tokenVersion) {
      this.userId = userId;
      this.username = username;
      this.nickname = nickname;
      this.role = role;
      this.enabled = enabled;
      this.tokenVersion = tokenVersion;
    }

    public Long getUserId() {
      return userId;
    }

    public String getUsername() {
      return username;
    }

    public String getNickname() {
      return nickname;
    }

    public String getRole() {
      return role;
    }

    public Boolean getEnabled() {
      return enabled;
    }

    public Integer getTokenVersion() {
      return tokenVersion;
    }
  }
}
