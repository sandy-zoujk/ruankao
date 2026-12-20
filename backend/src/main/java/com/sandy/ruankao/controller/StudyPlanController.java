/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：StudyPlanController.java 功能：学习计划接口 */
package com.sandy.ruankao.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.config.AuthInterceptor;
import com.sandy.ruankao.entity.StudyPlan;
import com.sandy.ruankao.mapper.StudyPlanMapper;
import com.sandy.ruankao.service.AuthService;
import java.util.List;
import javax.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 学习计划的新增、查询、修改和删除接口。
 *
 * @author zoujunke
 */
@RestController
@RequestMapping("/plans")
public class StudyPlanController {
  private static final Logger log = LoggerFactory.getLogger(StudyPlanController.class);
  private final StudyPlanMapper mapper;

  public StudyPlanController(StudyPlanMapper mapper) {
    this.mapper = mapper;
  }

  @GetMapping
  public ApiResponse<List<StudyPlan>> list(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session) {
    List<StudyPlan> items = mapper.findAll(session.getUserId());
    log.debug("学习计划查询完成 userId={} count={}", session.getUserId(), items.size());
    return ApiResponse.ok(items);
  }

  @PostMapping
  public ApiResponse<StudyPlan> create(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @Valid @RequestBody StudyPlan plan) {
    plan.setId(null);
    plan.setUserId(session.getUserId());
    mapper.insert(plan);
    log.info("已新增学习计划 userId={} id={}", session.getUserId(), plan.getId());
    return ApiResponse.ok("计划已创建", mapper.findById(plan.getId(), session.getUserId()));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<StudyPlan>> update(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id,
      @Valid @RequestBody StudyPlan input) {
    StudyPlan plan = mapper.findById(id, session.getUserId());
    if (plan == null) return ResponseEntity.notFound().build();
    // 只更新前端可维护字段，主键和创建时间继续使用数据库原值。
    plan.setTitle(input.getTitle());
    plan.setCategory(input.getCategory());
    plan.setPlanDate(input.getPlanDate());
    plan.setDurationMinutes(input.getDurationMinutes());
    plan.setCompleted(input.getCompleted());
    plan.setNotes(input.getNotes());
    mapper.update(plan);
    log.info("已更新学习计划 userId={} id={}", session.getUserId(), id);
    return ResponseEntity.ok(ApiResponse.ok("计划已更新", mapper.findById(id, session.getUserId())));
  }

  @PatchMapping("/{id}/toggle")
  public ResponseEntity<ApiResponse<StudyPlan>> toggle(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id) {
    if (mapper.findById(id, session.getUserId()) == null) return ResponseEntity.notFound().build();
    // 完成状态在 SQL 中原子取反，减少并发请求造成的状态覆盖。
    mapper.toggle(id, session.getUserId());
    log.info("已切换计划状态 userId={} id={}", session.getUserId(), id);
    return ResponseEntity.ok(ApiResponse.ok(mapper.findById(id, session.getUserId())));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id) {
    if (mapper.delete(id, session.getUserId()) == 0) return ResponseEntity.notFound().build();
    log.info("已删除学习计划 userId={} id={}", session.getUserId(), id);
    return ResponseEntity.noContent().build();
  }
}
