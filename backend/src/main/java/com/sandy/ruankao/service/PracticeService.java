package com.sandy.ruankao.service;

import com.sandy.ruankao.dto.PracticeSubmission;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import com.sandy.ruankao.service.GradedPaper.GradedAnswer;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** @author zoujunke */
public class PracticeService {
  private static final int MIN_QUESTION_COUNT = 1;
  private static final int MAX_QUESTION_COUNT = 100;
  private static final Logger log = LoggerFactory.getLogger(PracticeService.class);
  private final JdbcTemplate jdbc;
  private final WrongAnswerReview reviews;

  public PracticeService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
    reviews = new WrongAnswerReview(jdbc);
  }

  public static final class Chapter {
    public final String chapter;
    public final int questionCount;

    Chapter(String chapter, int questionCount) {
      this.chapter = chapter;
      this.questionCount = questionCount;
    }
  }

  public List<Chapter> chapters() {
    List<Chapter> chapters = jdbc.query(
        "SELECT chapter,COUNT(*) AS questionCount FROM question_bank WHERE enabled=1 GROUP BY chapter ORDER BY chapter",
        (rs, n) -> new Chapter(rs.getString("chapter"), rs.getInt("questionCount")));
    log.debug("查询练习章节 availableChapters={}", chapters.size());
    return chapters;
  }

  @Transactional(rollbackFor = Exception.class)
  public PracticeAttempt.Detail create(Long userId, String chapter, int count) {
    List<Long> ids = drawQuestions(chapter, count);
    KeyHolder kh = new GeneratedKeyHolder();
    String finalChapter = chapter == null || chapter.trim().isEmpty() ? null : chapter.trim();
    jdbc.update(
        c -> {
          PreparedStatement ps =
              c.prepareStatement(
                  "INSERT INTO practice_attempt(user_id,chapter,question_count,submitted) VALUES(?,?,?,0)",
                  new String[] {"id"});
          ps.setLong(1, userId);
          ps.setString(2, finalChapter);
          ps.setInt(3, count);
          return ps;
        },
        kh);
    long attemptId = Objects.requireNonNull(kh.getKey()).longValue();
    for (int i = 0; i < ids.size(); i++) {
      jdbc.update(
          "INSERT INTO practice_answer(attempt_id,question_id,sequence_no) VALUES(?,?,?)",
          attemptId,
          ids.get(i),
          i + 1);
    }
    PracticeAttempt.Detail result = detail(userId, attemptId, false);
    log.info("已组卷 userId={} attemptId={} questionCount={}", userId, attemptId, count);
    return result;
  }

  @Transactional(rollbackFor = Exception.class)
  public PracticeAttempt.Detail submit(
      Long userId, Long attemptId, PracticeSubmission submission) {
    // 先锁定试卷再检查交卷状态，避免并发请求重复累计章节答题数。
    PracticeAttempt.Detail attempt = findAttempt(userId, attemptId, true);
    if (attempt.submitted) {
      return detail(userId, attemptId, true);
    }
    GradedPaper paper = new GradedPaper(reviewQuestions(attemptId), submission.choicesByQuestion());
    LocalDate submittedOn = LocalDate.now();
    for (GradedAnswer answer : paper.answers) {
      recordAnswer(userId, attemptId, answer, submittedOn);
    }
    jdbc.update(
        "UPDATE practice_attempt SET correct_count=?,score=?,submitted=1,submitted_at=CURRENT_TIMESTAMP WHERE id=? AND user_id=? AND submitted=0",
        paper.correctCount,
        paper.score,
        attemptId,
        userId);
    PracticeAttempt.Detail result = detail(userId, attemptId, true);
    log.info("已交卷 userId={} attemptId={} questionCount={}", userId, attemptId, paper.answers.size());
    return result;
  }

  private List<Long> drawQuestions(String chapter, int count) {
    if (count < MIN_QUESTION_COUNT || count > MAX_QUESTION_COUNT) {
      throw new IllegalArgumentException("题量必须在 1 到 100 之间");
    }
    String condition = chapter == null || chapter.trim().isEmpty() ? "" : " AND chapter=?";
    Object[] args =
        condition.isEmpty() ? new Object[] {count} : new Object[] {chapter.trim(), count};
    List<Long> ids =
        jdbc.query(
            "SELECT id FROM question_bank WHERE enabled=1" + condition + " ORDER BY RAND() LIMIT ?",
            args,
            (rs, n) -> rs.getLong(1));
    if (ids.size() < count) {
      throw new IllegalArgumentException("当前条件仅有 " + ids.size() + " 道可用题目");
    }
    return ids;
  }

  private void recordAnswer(Long userId, Long attemptId, GradedAnswer answer, LocalDate submittedOn) {
    jdbc.update(
        "UPDATE practice_answer SET selected_option=?,correct=? WHERE attempt_id=? AND question_id=?",
        answer.selected, answer.correct, attemptId, answer.question.id);
    updateChapter(userId, answer.question.chapter, answer.correct, submittedOn);
    if (!answer.correct) {
      reviews.schedule(userId, answer, submittedOn);
    }
  }

  public PracticeAttempt.Detail detail(Long userId, Long attemptId, boolean includeAnswers) {
    PracticeAttempt.Detail attempt = findAttempt(userId, attemptId, false);
    if (attempt.submitted && includeAnswers) {
      attempt.questions.addAll(reviewQuestions(attemptId));
    } else {
      attempt.questions.addAll(jdbc.query(QUESTION_COLUMNS + FROM_ATTEMPT,
          (row, index) -> new PracticeQuestion(row), attemptId));
    }
    log.debug("查询练习 userId={} attemptId={} questionCount={}", userId, attemptId, attempt.questions.size());
    return attempt;
  }

  private static final String ATTEMPT_COLUMNS =
      "id,chapter,question_count AS questionCount,correct_count AS correctCount,score,"
          + "started_at AS startedAt,submitted_at AS submittedAt";

  public List<PracticeAttempt> history(Long userId) {
    return jdbc.query(
        "SELECT " + ATTEMPT_COLUMNS + " FROM practice_attempt"
            + " WHERE user_id=? AND submitted=1 ORDER BY submitted_at DESC LIMIT 50",
        (rs, n) -> new PracticeAttempt(rs), userId);
  }

  public static final class Statistics {
    public final long attemptCount;
    public final long questionCount;
    public final long correctCount;

    Statistics(long attempts, long questions, long correct) {
      attemptCount = attempts;
      questionCount = questions;
      correctCount = correct;
    }

    public double getAccuracy() {
      return StudyRate.percent(correctCount, questionCount);
    }
  }

  public Statistics stats(Long userId) {
    return jdbc.queryForObject(
        "SELECT COUNT(*) AS attemptCount,COALESCE(SUM(question_count),0) AS questionCount,"
            + "COALESCE(SUM(correct_count),0) AS correctCount FROM practice_attempt"
            + " WHERE user_id=? AND submitted=1",
        (rs, n) -> new Statistics(rs.getLong("attemptCount"), rs.getLong("questionCount"),
            rs.getLong("correctCount")), userId);
  }

  private PracticeAttempt.Detail findAttempt(Long userId, Long id, boolean lock) {
    List<PracticeAttempt.Detail> attempts = jdbc.query(
        "SELECT " + ATTEMPT_COLUMNS + ",submitted FROM practice_attempt WHERE id=? AND user_id=?"
            + (lock ? " FOR UPDATE" : ""),
        (rs, n) -> new PracticeAttempt.Detail(rs), id, userId);
    if (attempts.isEmpty()) {
      throw new IllegalArgumentException("练习记录不存在");
    }
    return attempts.get(0);
  }

  private static final String QUESTION_COLUMNS =
      "SELECT q.id,q.question_code AS questionCode,q.chapter,q.content,"
          + "q.option_a AS optionA,q.option_b AS optionB,q.option_c AS optionC,q.option_d AS optionD,"
          + "a.sequence_no AS sequenceNo";
  private static final String FROM_ATTEMPT =
      " FROM practice_answer a JOIN question_bank q ON q.id=a.question_id"
          + " WHERE a.attempt_id=? ORDER BY a.sequence_no";

  private List<PracticeQuestion.Review> reviewQuestions(Long attemptId) {
    return jdbc.query(
        QUESTION_COLUMNS + ",q.correct_option AS correctOption,q.explanation,"
            + "a.selected_option AS selectedOption,a.correct" + FROM_ATTEMPT,
        (row, index) -> new PracticeQuestion.Review(row), attemptId);
  }

  private void updateChapter(Long userId, String chapter, boolean correct, LocalDate submittedOn) {
    jdbc.update(
        "UPDATE knowledge_chapter SET question_count=question_count+1,correct_count=correct_count+?,last_review_date=? WHERE user_id=? AND name=?",
        correct ? 1 : 0,
        submittedOn,
        userId,
        chapter);
  }
}
