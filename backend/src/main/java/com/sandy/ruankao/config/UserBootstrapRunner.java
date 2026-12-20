package com.sandy.ruankao.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sandy.ruankao.entity.SysUser;
import com.sandy.ruankao.mapper.SysUserMapper;
import com.sandy.ruankao.service.UserDataService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 仅为已授权的管理员初始化历史学习数据。
 *
 * @author zoujunke
 */
@Component
@Order(1)
public class UserBootstrapRunner implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(UserBootstrapRunner.class);
  private final SysUserMapper userMapper;
  private final UserDataService userDataService;
  private final String adminUsername;

  public UserBootstrapRunner(
      SysUserMapper userMapper,
      UserDataService userDataService,
      @Value("${app.admin.username:admin}") String adminUsername) {
    this.userMapper = userMapper;
    this.userDataService = userDataService;
    this.adminUsername = adminUsername.trim();
  }

  @Override
  public void run(ApplicationArguments args) {
    // 启动时不得根据用户名提升权限，也不能将旧数据交给同名普通账号。
    SysUser admin = userMapper.findByUsername(adminUsername);
    if (admin != null && SysUser.ROLE_ADMIN.equals(admin.getRole())
        && Boolean.TRUE.equals(admin.getEnabled())) {
      userDataService.provision(admin.getId(), true);
    } else {
      log.warn("未配置已启用的管理员，跳过历史数据归属");
    }
  }
}
