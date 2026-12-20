package com.sandy.ruankao.service;

import com.sandy.ruankao.common.PageRequest;
import com.sandy.ruankao.common.PageResult;
import com.sandy.ruankao.entity.KnowledgeChapter;
import com.sandy.ruankao.entity.WrongQuestion;
import com.sandy.ruankao.mapper.KnowledgeChapterMapper;
import com.sandy.ruankao.mapper.WrongQuestionMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 维护个人章节掌握情况和关联的错题复习记录。
 *
 * @author zoujunke
 */
@Service
public class ChapterStudyService {
  private static final Logger log = LoggerFactory.getLogger(ChapterStudyService.class);
  private final KnowledgeChapterMapper chapters;
  private final WrongQuestionMapper mistakes;

  public ChapterStudyService(KnowledgeChapterMapper chapters, WrongQuestionMapper mistakes) {
    this.chapters = chapters;
    this.mistakes = mistakes;
  }

  @Transactional(readOnly = true, rollbackFor = Exception.class)
  public PageResult<KnowledgeChapter> progress(Long userId, PageRequest page) {
    List<KnowledgeChapter> items = chapters.findPage(userId, page.size, page.offset());
    return new PageResult<>(items, chapters.count(userId), page);
  }

  public List<KnowledgeChapter> chapterOptions(Long userId) {
    return chapters.findAll(userId);
  }

  @Transactional(rollbackFor = Exception.class)
  public KnowledgeChapter addChapter(Long userId, KnowledgeChapter chapter) {
    chapter.setId(null);
    chapter.setUserId(userId);
    chapters.insert(chapter);
    log.info("已新增知识章节 userId={} id={}", userId, chapter.getId());
    return chapters.findById(chapter.getId(), userId);
  }

  @Transactional(rollbackFor = Exception.class)
  public Optional<KnowledgeChapter> recordProgress(Long userId, Long id, KnowledgeChapter chapter) {
    chapter.setId(id);
    chapter.setUserId(userId);
    // 手工更新本身算一次复习，不能沿用表格行中的旧日期。
    chapter.setLastReviewDate(LocalDate.now());
    chapters.update(chapter);
    Optional<KnowledgeChapter> saved = Optional.ofNullable(chapters.findById(id, userId));
    saved.ifPresent(item -> log.info("已更新知识章节 userId={} id={} mastery={}",
        userId, id, item.getMastery()));
    return saved;
  }

  public List<WrongQuestion> reviewList(Long userId) {
    return mistakes.findAll(userId);
  }

  @Transactional(rollbackFor = Exception.class)
  public WrongQuestion noteMistake(Long userId, Long chapterId, WrongQuestion question) {
    question.setId(null);
    question.setUserId(userId);
    question.setChapter(resolveChapter(userId, chapterId, question.getChapter()));
    if (question.getNextReviewDate() == null) {
      question.setNextReviewDate(ReviewSchedule.afterMistake(LocalDate.now()));
    }
    mistakes.insert(question);
    log.info("已新增错题 userId={} id={}", userId, question.getId());
    return mistakes.findById(question.getId(), userId);
  }

  private KnowledgeChapter resolveChapter(Long userId, Long chapterId, KnowledgeChapter nested) {
    // 兼容旧客户端的 chapter.id。两种来源都按当前账号查验，查询参数优先。
    if (chapterId == null && nested != null) {
      chapterId = nested.getId();
    }
    if (chapterId == null) {
      return null;
    }
    KnowledgeChapter chapter = chapters.findById(chapterId, userId);
    if (chapter == null) {
      throw new IllegalArgumentException("章节不存在或无权访问");
    }
    return chapter;
  }

  @Transactional(rollbackFor = Exception.class)
  public Optional<WrongQuestion> review(Long userId, Long id, boolean mastered) {
    LocalDate nextDate = ReviewSchedule.afterReview(mastered, LocalDate.now());
    if (mistakes.updateReview(id, userId, mastered, nextDate) == 0) {
      return Optional.empty();
    }
    WrongQuestion question = mistakes.findById(id, userId);
    log.info("错题复习 userId={} id={} mastered={} reviewCount={}",
        userId, id, mastered, question.getReviewCount());
    return Optional.of(question);
  }

  public boolean forgetMistake(Long userId, Long id) {
    boolean removed = mistakes.delete(id, userId) > 0;
    if (removed) {
      log.info("已删除错题 userId={} id={}", userId, id);
    }
    return removed;
  }
}
