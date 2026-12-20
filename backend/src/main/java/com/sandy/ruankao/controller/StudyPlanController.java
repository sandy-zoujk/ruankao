package com.sandy.ruankao.controller;

import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.config.AuthInterceptor;
import com.sandy.ruankao.entity.StudyPlan;
import com.sandy.ruankao.service.AuthService;
import com.sandy.ruankao.service.StudyPlanService;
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
  private final StudyPlanService plans;

  public StudyPlanController(StudyPlanService plans) {
    this.plans = plans;
  }

  @GetMapping
  public ApiResponse<List<StudyPlan>> list(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session) {
    return ApiResponse.ok(plans.calendar(session.getUserId()));
  }

  @PostMapping
  public ApiResponse<StudyPlan> create(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @Valid @RequestBody StudyPlan plan) {
    return ApiResponse.ok("计划已创建", plans.schedule(session.getUserId(), plan));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<StudyPlan>> update(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id,
      @Valid @RequestBody StudyPlan input) {
    return ResponseEntity.of(plans.revise(session.getUserId(), id, input)
        .map(saved -> ApiResponse.ok("计划已更新", saved)));
  }

  @PatchMapping("/{id}/toggle")
  public ResponseEntity<ApiResponse<StudyPlan>> toggle(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id) {
    return ResponseEntity.of(plans.toggleCompletion(session.getUserId(), id).map(ApiResponse::ok));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id) {
    return plans.cancel(session.getUserId(), id)
        ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
  }
}
