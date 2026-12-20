package com.sandy.ruankao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;
import java.util.Objects;

/**
 * 校验题库录入时的题干、选项与答案。
 *
 * @author zoujunke
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public final class QuestionDraft {
  private static final String OPTION_PATTERN = "[A-D]";
  public String questionCode;
  public String chapter;
  public String content;
  public String optionA;
  public String optionB;
  public String optionC;
  public String optionD;
  public String correctOption;
  public String explanation;
  public boolean enabled = true;

  @JsonSetter("enabled")
  public void readEnabled(String value) {
    enabled = value == null || Boolean.parseBoolean(value);
  }

  public void normalize() {
    questionCode = required(questionCode, "题目编号");
    chapter = required(chapter, "章节");
    content = required(content, "题干");
    optionA = required(optionA, "选项A");
    optionB = required(optionB, "选项B");
    optionC = required(optionC, "选项C");
    optionD = required(optionD, "选项D");
    correctOption = required(correctOption, "正确答案").toUpperCase();
    if (!correctOption.matches(OPTION_PATTERN)) {
      throw new IllegalArgumentException("正确答案只能是 A、B、C 或 D");
    }
    explanation = Objects.toString(explanation, "").trim();
  }

  private static String required(String value, String label) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalArgumentException(label + "不能为空");
    }
    return value.trim();
  }
}
