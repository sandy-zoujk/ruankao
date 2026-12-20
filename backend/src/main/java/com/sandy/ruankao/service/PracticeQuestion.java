package com.sandy.ruankao.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

final class PracticeQuestion {
  final long id;
  final String questionCode;
  final String chapter;
  final String correctOption;
  private final String content;
  private final String[] options;
  private final String explanation;
  private final int sequenceNo;
  private final String selectedOption;
  // MySQL 的 TINYINT(1) 和测试库的数值类型沿用各自的 JDBC 表示。
  private final Object correct;

  PracticeQuestion(ResultSet row) throws SQLException {
    id = row.getLong("id");
    questionCode = row.getString("questionCode");
    chapter = row.getString("chapter");
    content = row.getString("content");
    options = new String[] {
      row.getString("optionA"), row.getString("optionB"),
      row.getString("optionC"), row.getString("optionD")
    };
    correctOption = row.getString("correctOption");
    explanation = row.getString("explanation");
    sequenceNo = row.getInt("sequenceNo");
    selectedOption = row.getString("selectedOption");
    correct = row.getObject("correct");
  }

  String reviewPrompt() {
    StringBuilder prompt = new StringBuilder(content);
    for (int i = 0; i < options.length; i++)
      prompt.append('\n').append((char) ('A' + i)).append(". ").append(options[i]);
    return prompt.toString();
  }

  String solution() {
    String answer = "正确答案：" + correctOption;
    return explanation == null || explanation.isEmpty() ? answer : answer + "\n解析：" + explanation;
  }

  Map<String, Object> visibleFields(boolean revealAnswers) {
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("id", id);
    fields.put("questionCode", questionCode);
    fields.put("chapter", chapter);
    fields.put("content", content);
    for (int i = 0; i < options.length; i++) fields.put("option" + (char) ('A' + i), options[i]);
    fields.put("sequenceNo", sequenceNo);
    if (revealAnswers) {
      fields.put("selectedOption", selectedOption);
      fields.put("correctOption", correctOption);
      fields.put("correct", correct);
      fields.put("explanation", explanation);
    }
    return fields;
  }
}
