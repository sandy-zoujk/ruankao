/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticeController.java 功能：章节练习接口 */
package com.sandy.ruankao.controller;

import com.sandy.ruankao.dto.PracticeSubmission;
import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.config.AuthInterceptor;
import com.sandy.ruankao.service.AuthService;
import com.sandy.ruankao.service.PracticeService;
import com.sandy.ruankao.service.PracticeAttempt;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/practice")
/** @author zoujunke */
public class PracticeController {
  private final PracticeService service;

  public PracticeController(PracticeService service) {
    this.service = service;
  }

  @GetMapping("/chapters")
  public ApiResponse<List<PracticeService.Chapter>> chapters() {
    return ApiResponse.ok(service.chapters());
  }

  public static final class PracticeSetup {
    public String chapter;
    public Integer questionCount = 10;
  }

  @PostMapping("/attempts")
  public ApiResponse<PracticeAttempt.Detail> create(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession user,
      @RequestBody PracticeSetup setup) {
    if (setup.questionCount == null) throw new IllegalArgumentException("请填写题量");
    return ApiResponse.ok(service.create(user.getUserId(), setup.chapter, setup.questionCount));
  }

  @PostMapping("/attempts/{id}/submit")
  public ApiResponse<PracticeAttempt.Detail> submit(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession user,
      @PathVariable Long id,
      @RequestBody PracticeSubmission submission) {
    return ApiResponse.ok("交卷成功", service.submit(user.getUserId(), id, submission));
  }

  @GetMapping("/attempts/{id}")
  public ApiResponse<PracticeAttempt.Detail> detail(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession user,
      @PathVariable Long id) {
    return ApiResponse.ok(service.detail(user.getUserId(), id, true));
  }

  @GetMapping("/history")
  public ApiResponse<List<PracticeAttempt>> history(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession user) {
    return ApiResponse.ok(service.history(user.getUserId()));
  }

  @GetMapping("/stats")
  public ApiResponse<PracticeService.Statistics> stats(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession user) {
    return ApiResponse.ok(service.stats(user.getUserId()));
  }
}
