package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.*;

import com.sandy.ruankao.entity.KnowledgeChapter;
import com.sandy.ruankao.entity.StudyPlan;
import com.sandy.ruankao.entity.SysUser;
import com.sandy.ruankao.entity.WrongQuestion;
import com.sandy.ruankao.mapper.KnowledgeChapterMapper;
import com.sandy.ruankao.mapper.StudyPlanMapper;
import com.sandy.ruankao.mapper.SysUserMapper;
import com.sandy.ruankao.mapper.WrongQuestionMapper;
import com.sandy.ruankao.service.AuthService;
import com.sandy.ruankao.service.UserAdminService;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 用户权限、JWT 失效和业务数据隔离集成测试。
 *
 * @author zoujunke
 */
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class UserPermissionIntegrationTest {
  @Autowired private AuthService authService;
  @Autowired private UserAdminService userAdminService;
  @Autowired private StudyPlanMapper planMapper;
  @Autowired private KnowledgeChapterMapper chapterMapper;
  @Autowired private WrongQuestionMapper wrongQuestionMapper;
  @Autowired private SysUserMapper userMapper;

  @Test
  void shouldEnforcePermissionsAndUserDataIsolation() {
    SysUser candidate = authService.register("operator", "Admin12345!", "管理员");
    userMapper.updateRole(candidate.getId(), SysUser.ROLE_ADMIN);
    SysUser admin = userMapper.findById(candidate.getId());
    SysUser userA = authService.register("integration_a", "User12345!", "用户A");
    SysUser userB = authService.register("integration_b", "User12345!", "用户B");
    assertEquals(SysUser.ROLE_ADMIN, admin.getRole());
    assertEquals(14, chapterMapper.count(userA.getId()));
    assertEquals(14, chapterMapper.count(userB.getId()));
    assertEquals(
        "管理员",
        authService
            .profileResult(
                new AuthService.UserSession(
                    admin.getId(),
                    admin.getUsername(),
                    admin.getNickname(),
                    admin.getRole(),
                    true,
                    0))
            .get("roleLabel"));
    assertEquals("全部权限", authService.login("operator", "Admin12345!").get("permissionSummary"));

    String userBToken = (String) authService.login("integration_b", "User12345!").get("token");
    userAdminService.updateRole(admin.getId(), userB.getId(), SysUser.ROLE_ADMIN);
    assertNull(authService.authenticateToken(userBToken));
    assertEquals(SysUser.ROLE_ADMIN, userMapper.findById(userB.getId()).getRole());
    assertThrows(IllegalArgumentException.class, () -> authService.register("ADMIN", "Admin12345!", "管理员"));
    assertEquals(SysUser.ROLE_ADMIN, userMapper.findById(userB.getId()).getRole());

    StudyPlan plan = new StudyPlan();
    plan.setUserId(userA.getId());
    plan.setTitle("A的学习计划");
    plan.setCategory("项目管理");
    plan.setPlanDate(LocalDate.now());
    planMapper.insert(plan);
    assertEquals(1, planMapper.summarize(userA.getId()).totalPlans);
    assertEquals(0, planMapper.summarize(userB.getId()).totalPlans);
    assertNull(planMapper.findById(plan.getId(), userB.getId()));

    KnowledgeChapter userBChapter = chapterMapper.findAll(userB.getId()).get(0);
    WrongQuestion question = new WrongQuestion();
    question.setUserId(userB.getId());
    question.setTitle("用户B错题");
    question.setContent("测试内容");
    question.setErrorReason("知识点不熟");
    question.setChapter(userBChapter);
    wrongQuestionMapper.insert(question);
    assertNotNull(wrongQuestionMapper.findById(question.getId(), userB.getId()));
    assertNull(wrongQuestionMapper.findById(question.getId(), userA.getId()));

    Map<String, Object> login = authService.login("integration_a", "User12345!");
    String oldToken = (String) login.get("token");
    assertNotNull(authService.authenticateToken(oldToken));

    userAdminService.updateStatus(admin.getId(), userA.getId(), false);
    assertNull(authService.authenticateToken(oldToken));
    userAdminService.updateStatus(admin.getId(), userA.getId(), true);

    String passwordToken = (String) authService.login("integration_a", "User12345!").get("token");
    authService.changePassword(userA.getId(), "User12345!", "User45678!");
    assertNull(authService.authenticateToken(passwordToken));
    assertThrows(
        IllegalArgumentException.class, () -> authService.login("integration_a", "User12345!"));
    assertNotNull(authService.login("integration_a", "User45678!").get("token"));
  }
}
