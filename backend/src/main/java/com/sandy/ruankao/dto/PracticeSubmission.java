/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticeSubmission.java 功能：交卷答案 */
package com.sandy.ruankao.dto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    Map<Long, String> choices = new HashMap<>();
    if (answers == null) return choices;
    for (Answer answer : answers) {
      if (answer == null || answer.questionId == null)
        throw new IllegalArgumentException("缺少题目编号");
      String option = answer.selectedOption == null ? "" : answer.selectedOption.trim().toUpperCase();
      if (!option.isEmpty() && !option.matches("[A-D]"))
        throw new IllegalArgumentException("答案只能是 A、B、C 或 D");
      choices.put(answer.questionId, option.isEmpty() ? null : option);
    }
    return choices;
  }
}
