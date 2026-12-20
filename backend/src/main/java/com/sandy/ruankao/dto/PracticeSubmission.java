package com.sandy.ruankao.dto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 按题目编号整理作答，保留未作答题目。
 *
 * @author zoujunke
 */
public final class PracticeSubmission {
  public List<Answer> answers;

  public static final class Answer {
    public Long questionId;
    public String selectedOption;

    public Answer() {}

    public Answer(Long questionId, String selectedOption) {
      this.questionId = questionId;
      this.selectedOption = selectedOption;
    }
  }

  public Map<Long, String> choicesByQuestion() {
    Map<Long, String> choices = new HashMap<>(answers == null ? 0 : answers.size());
    if (answers == null) {
      return choices;
    }
    for (Answer answer : answers) {
      if (answer == null || answer.questionId == null) {
        throw new IllegalArgumentException("缺少题目编号");
      }
      String option = answer.selectedOption == null ? "" : answer.selectedOption.trim().toUpperCase();
      if (!option.isEmpty() && !option.matches("[A-D]")) {
        throw new IllegalArgumentException("答案只能是 A、B、C 或 D");
      }
      choices.put(answer.questionId, option.isEmpty() ? null : option);
    }
    return choices;
  }
}
