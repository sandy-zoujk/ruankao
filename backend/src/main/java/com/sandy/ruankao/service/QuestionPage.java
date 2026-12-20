/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：QuestionPage.java 功能：题库检索结果及分页信息 */
package com.sandy.ruankao.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class QuestionPage {
  public final List<Entry> items;
  public final long total;
  public final int page;
  public final int size;

  QuestionPage(List<Entry> items, long total, int page, int size) {
    this.items = items;
    this.total = total;
    this.page = page;
    this.size = size;
  }

  public static final class Entry {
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

    Entry(ResultSet row) throws SQLException {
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
}
