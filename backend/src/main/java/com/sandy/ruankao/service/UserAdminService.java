package com.sandy.ruankao.service;

import com.sandy.ruankao.common.PageResult;
import com.sandy.ruankao.common.PageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sandy.ruankao.dto.UserSummaryResponse;
import com.sandy.ruankao.entity.SysUser;
import com.sandy.ruankao.mapper.SysUserMapper;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 管理员用户查询与账号状态管理服务。
 *
 * @author zoujunke
 */
@Service
public class UserAdminService {
  private static final Logger log = LoggerFactory.getLogger(UserAdminService.class);
  private final SysUserMapper userMapper;
  private final String defaultAdminUsername;

  public UserAdminService(
      SysUserMapper userMapper, @Value("${app.admin.username:admin}") String defaultAdminUsername) {
    this.userMapper = userMapper;
    this.defaultAdminUsername = defaultAdminUsername.trim();
  }

  public PageResult<UserSummaryResponse> list(
      String keyword, Boolean enabled, String role, int page, int size) {
    PageRequest request = new PageRequest(page, size);
    String normalized = keyword == null ? null : keyword.trim();
    String normalizedRole = normalizeRole(role, true);
    List<UserSummaryResponse> result = new ArrayList<UserSummaryResponse>();
    for (SysUser user :
        userMapper.findPage(normalized, enabled, normalizedRole, request.size, request.offset())) {
      result.add(summary(user));
    }
    long total = userMapper.countFiltered(normalized, enabled, normalizedRole);
    log.debug("用户分页查询完成 page={} size={} count={}", request.page, request.size, result.size());
    return new PageResult<>(result, total, request);
  }

  public UserSummaryResponse updateStatus(Long operatorId, Long targetId, boolean enabled) {
    SysUser target = userMapper.findById(targetId);
    if (target == null) {
      throw new IllegalArgumentException("用户不存在");
    }
    if (Boolean.valueOf(enabled).equals(target.getEnabled())) {
      return summary(target);
    }
    if (operatorId.equals(targetId) && !enabled) {
      throw new IllegalArgumentException("不能停用当前管理员账号");
    }
    if (!enabled && isDefaultAdmin(target)) {
      throw new IllegalArgumentException("不能停用默认管理员账号");
    }
    if (!enabled
        && SysUser.ROLE_ADMIN.equals(target.getRole())
        && userMapper.countEnabledAdmins() <= 1) {
      throw new IllegalArgumentException("系统必须至少保留一个启用的管理员");
    }
    userMapper.updateStatus(targetId, enabled);
    log.info("账号状态已调整 operatorId={} targetId={} enabled={}", operatorId, targetId, enabled);
    return summary(userMapper.findById(targetId));
  }

  public UserSummaryResponse updateRole(Long operatorId, Long targetId, String role) {
    String normalizedRole = normalizeRole(role, false);
    SysUser target = userMapper.findById(targetId);
    if (target == null) {
      throw new IllegalArgumentException("用户不存在");
    }
    if (normalizedRole.equals(target.getRole())) {
      return summary(target);
    }
    if (operatorId.equals(targetId) && SysUser.ROLE_USER.equals(normalizedRole)) {
      throw new IllegalArgumentException("不能降级当前管理员账号");
    }
    if (isDefaultAdmin(target) && SysUser.ROLE_USER.equals(normalizedRole)) {
      throw new IllegalArgumentException("不能降级默认管理员账号");
    }
    if (SysUser.ROLE_ADMIN.equals(target.getRole())
        && SysUser.ROLE_USER.equals(normalizedRole)
        && Boolean.TRUE.equals(target.getEnabled())
        && userMapper.countEnabledAdmins() <= 1) {
      throw new IllegalArgumentException("系统必须至少保留一个启用的管理员");
    }
    userMapper.updateRole(targetId, normalizedRole);
    log.info("用户角色已调整 operatorId={} targetId={} role={}", operatorId, targetId, normalizedRole);
    return summary(userMapper.findById(targetId));
  }

  private UserSummaryResponse summary(SysUser user) {
    return new UserSummaryResponse(user, isDefaultAdmin(user));
  }

  private boolean isDefaultAdmin(SysUser user) {
    return user.getUsername() != null && user.getUsername().equalsIgnoreCase(defaultAdminUsername);
  }

  private String normalizeRole(String role, boolean optional) {
    if (role == null || role.trim().isEmpty()) {
      if (optional) {
        return null;
      }
      throw new IllegalArgumentException("角色不能为空");
    }
    String value = role.trim().toUpperCase();
    if (!SysUser.ROLE_ADMIN.equals(value) && !SysUser.ROLE_USER.equals(value)) {
      throw new IllegalArgumentException("角色只能是 ADMIN 或 USER");
    }
    return value;
  }
}
