package com.sandy.ruankao.controller;

import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.config.AuthInterceptor;
import com.sandy.ruankao.entity.WrongQuestion;
import com.sandy.ruankao.service.AuthService;
import com.sandy.ruankao.service.ChapterStudyService;
import java.util.List;
import javax.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 错题记录、复习状态及删除接口。
 *
 * @author zoujunke
 */
@RestController
@RequestMapping("/wrong-questions")
public class WrongQuestionController {
  private final ChapterStudyService study;

  public WrongQuestionController(ChapterStudyService study) {
    this.study = study;
  }

  @GetMapping
  public ApiResponse<List<WrongQuestion>> list(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session) {
    return ApiResponse.ok(study.reviewList(session.getUserId()));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<WrongQuestion>> create(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @Valid @RequestBody WrongQuestion question,
      @RequestParam(required = false) Long chapterId) {
    WrongQuestion saved = study.noteMistake(session.getUserId(), chapterId, question);
    return ResponseEntity.ok(ApiResponse.ok("错题已保存", saved));
  }

  public static final class ReviewDecision {
    public Boolean mastered;
  }

  @PatchMapping("/{id}/review")
  public ResponseEntity<ApiResponse<WrongQuestion>> review(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id,
      @RequestBody ReviewDecision body) {
    return ResponseEntity.of(study.review(session.getUserId(), id, Boolean.TRUE.equals(body.mastered))
        .map(ApiResponse::ok));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id) {
    return study.forgetMistake(session.getUserId(), id)
        ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
  }
}
