package com.sandy.ruankao.service;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 题库管理列表中的完整题目，仅供管理员查询。
 *
 * @author zoujunke
 */
public final class QuestionEntry {
  public final long id;
  public final String questionCode;
  public final String chapter;
  public final String content;
  public final String optionA;
  public final String optionB;
  public final String optionC;
  public final String optionD;
  public final String correctOption;
  public final String explanation;
  public final Object enabled;
  public final Object createdAt;
  public final Object updatedAt;

  QuestionEntry(ResultSet row) throws SQLException {
    id = row.getLong("id");
    questionCode = row.getString("questionCode");
    chapter = row.getString("chapter");
    content = row.getString("content");
    optionA = row.getString("optionA");
    optionB = row.getString("optionB");
    optionC = row.getString("optionC");
    optionD = row.getString("optionD");
    correctOption = row.getString("correctOption");
    explanation = row.getString("explanation");
    enabled = row.getObject("enabled");
    createdAt = row.getObject("createdAt");
    updatedAt = row.getObject("updatedAt");
  }
}
