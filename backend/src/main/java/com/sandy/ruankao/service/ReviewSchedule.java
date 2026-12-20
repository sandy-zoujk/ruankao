package com.sandy.ruankao.service;

import com.sandy.ruankao.entity.WrongQuestion;
import java.time.LocalDate;

/**
 * 答错时重新排期，只有主动复习才计入复习次数。
 *
 * @author zoujunke
 */
public final class ReviewSchedule {
  private static final int RETRY_DAYS = 3;

  private ReviewSchedule() {}

  public static LocalDate afterMistake(LocalDate answeredOn) {
    return answeredOn.plusDays(1);
  }

  public static void recordReview(WrongQuestion question, boolean mastered, LocalDate reviewedOn) {
    question.setMastered(mastered);
    question.setReviewCount(question.getReviewCount() + 1);
    question.setNextReviewDate(mastered ? null : reviewedOn.plusDays(RETRY_DAYS));
  }
}
