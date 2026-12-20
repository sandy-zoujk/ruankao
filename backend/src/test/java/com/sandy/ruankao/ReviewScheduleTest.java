package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.*;

import com.sandy.ruankao.service.ReviewSchedule;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReviewScheduleTest {
  @Test
  void retryCrossesMonthAndMasteryEndsSchedule() {
    LocalDate day = LocalDate.of(2024, 2, 28);
    assertEquals(LocalDate.of(2024, 2, 29), ReviewSchedule.afterMistake(day));
    LocalDate retry = ReviewSchedule.afterReview(false, day);
    assertEquals(LocalDate.of(2024, 3, 2), retry);
    assertNull(ReviewSchedule.afterReview(true, retry));
  }
}
