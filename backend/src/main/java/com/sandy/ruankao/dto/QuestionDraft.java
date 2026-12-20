/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：QuestionDraft.java 功能：题目草稿 */
package com.sandy.ruankao.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;
import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class QuestionDraft {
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
    if (!correctOption.matches("[A-D]"))
      throw new IllegalArgumentException("正确答案只能是 A、B、C 或 D");
    explanation = Objects.toString(explanation, "").trim();
  }

  private static String required(String value, String label) {
    if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(label + "不能为空");
    return value.trim();
  }
}
