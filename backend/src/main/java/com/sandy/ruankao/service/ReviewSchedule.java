package com.sandy.ruankao.service;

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

  public static LocalDate afterReview(boolean mastered, LocalDate reviewedOn) {
    return mastered ? null : reviewedOn.plusDays(RETRY_DAYS);
  }
}
