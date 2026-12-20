package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.*;

import com.sandy.ruankao.entity.WrongQuestion;
import com.sandy.ruankao.service.ReviewSchedule;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReviewScheduleTest {
  @Test
  void retryCrossesMonthAndMasteryEndsSchedule() {
    LocalDate day = LocalDate.of(2024, 2, 28);
    assertEquals(LocalDate.of(2024, 2, 29), ReviewSchedule.afterMistake(day));
    WrongQuestion question = new WrongQuestion();
    question.setReviewCount(2);
    ReviewSchedule.recordReview(question, false, day);
    assertEquals(LocalDate.of(2024, 3, 2), question.getNextReviewDate());
    ReviewSchedule.recordReview(question, true, question.getNextReviewDate());
    assertNull(question.getNextReviewDate());
    assertTrue(question.getMastered());
    assertEquals(4, question.getReviewCount());
  }
}
