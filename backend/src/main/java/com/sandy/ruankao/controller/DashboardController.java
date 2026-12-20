/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：DashboardController.java 功能：学习概览接口 */
package com.sandy.ruankao.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.config.AuthInterceptor;
import com.sandy.ruankao.service.StudyOverview;
import com.sandy.ruankao.mapper.KnowledgeChapterMapper;
import com.sandy.ruankao.mapper.StudyPlanMapper;
import com.sandy.ruankao.mapper.WrongQuestionMapper;
import com.sandy.ruankao.service.AuthService;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;

/**
 * 学习概览与统计数据接口。
 *
 * @author zoujunke
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {
  private static final Logger log = LoggerFactory.getLogger(DashboardController.class);
  private final StudyPlanMapper planMapper;
  private final KnowledgeChapterMapper chapterMapper;
  private final WrongQuestionMapper wrongMapper;

  public DashboardController(
      StudyPlanMapper planMapper,
      KnowledgeChapterMapper chapterMapper,
      WrongQuestionMapper wrongMapper) {
    this.planMapper = planMapper;
    this.chapterMapper = chapterMapper;
    this.wrongMapper = wrongMapper;
  }

  @GetMapping
  public ApiResponse<StudyOverview> dashboard(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session) {
    Long userId = session.getUserId();
    LocalDate today = LocalDate.now();
    // 保留接口原有的闭区间，概览页只显示从今天开始的七个自然日。
    StudyOverview overview = new StudyOverview(
        planMapper.count(userId),
        planMapper.countByCompleted(userId, true),
        wrongMapper.count(userId),
        wrongMapper.countByMastered(userId, false),
        planMapper.findBetween(userId, today, today.plusDays(7)),
        chapterMapper.findAll(userId));
    log.debug("学习概览查询完成 userId={} planCount={} chapterCount={}",
        userId, overview.totalPlans, overview.mastery.size());
    return ApiResponse.ok(overview);
  }
}
