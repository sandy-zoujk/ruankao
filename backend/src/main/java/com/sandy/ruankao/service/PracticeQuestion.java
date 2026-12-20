/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticeQuestion.java 功能：练习题目 */
package com.sandy.ruankao.service;

import java.sql.ResultSet;
import java.sql.SQLException;

public class PracticeQuestion {
  public final long id;
  public final String questionCode;
  public final String chapter;
  public final String content;
  public final String optionA;
  public final String optionB;
  public final String optionC;
  public final String optionD;
  public final int sequenceNo;

  PracticeQuestion(ResultSet row) throws SQLException {
    id = row.getLong("id");
    questionCode = row.getString("questionCode");
    chapter = row.getString("chapter");
    content = row.getString("content");
    optionA = row.getString("optionA");
    optionB = row.getString("optionB");
    optionC = row.getString("optionC");
    optionD = row.getString("optionD");
    sequenceNo = row.getInt("sequenceNo");
  }

  // 仅判分和交卷后的复盘读取答案。
  public static final class Review extends PracticeQuestion {
    public final String selectedOption;
    public final String correctOption;
    public final Object correct;
    public final String explanation;

    Review(ResultSet row) throws SQLException {
      super(row);
      selectedOption = row.getString("selectedOption");
      correctOption = row.getString("correctOption");
      correct = row.getObject("correct");
      explanation = row.getString("explanation");
    }

    String reviewPrompt() {
      return content + "\nA. " + optionA + "\nB. " + optionB + "\nC. " + optionC + "\nD. " + optionD;
    }

    String solution() {
      String answer = "正确答案：" + correctOption;
      return explanation == null || explanation.isEmpty() ? answer : answer + "\n解析：" + explanation;
    }
  }
}
