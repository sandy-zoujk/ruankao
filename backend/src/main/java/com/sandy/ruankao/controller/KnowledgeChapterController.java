package com.sandy.ruankao.controller;

import com.sandy.ruankao.common.PageResult;
import com.sandy.ruankao.common.PageRequest;
import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.config.AuthInterceptor;
import com.sandy.ruankao.entity.KnowledgeChapter;
import com.sandy.ruankao.service.AuthService;
import com.sandy.ruankao.service.ChapterStudyService;
import java.util.List;
import javax.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 知识章节及掌握度维护接口。
 *
 * @author zoujunke
 */
@RestController
@RequestMapping("/chapters")
public class KnowledgeChapterController {
  private final ChapterStudyService study;

  public KnowledgeChapterController(ChapterStudyService study) {
    this.study = study;
  }

  @GetMapping
  public ApiResponse<PageResult<KnowledgeChapter>> list(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "10") int size) {
    return ApiResponse.ok(study.progress(session.getUserId(), new PageRequest(page, size)));
  }

  @GetMapping("/options")
  public ApiResponse<List<KnowledgeChapter>> options(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session) {
    return ApiResponse.ok(study.chapterOptions(session.getUserId()));
  }

  @PostMapping
  public ApiResponse<KnowledgeChapter> create(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @Valid @RequestBody KnowledgeChapter chapter) {
    return ApiResponse.ok(study.addChapter(session.getUserId(), chapter));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<KnowledgeChapter>> update(
      @RequestAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE) AuthService.UserSession session,
      @PathVariable Long id,
      @Valid @RequestBody KnowledgeChapter input) {
    return ResponseEntity.of(study.recordProgress(session.getUserId(), id, input).map(ApiResponse::ok));
  }
}
