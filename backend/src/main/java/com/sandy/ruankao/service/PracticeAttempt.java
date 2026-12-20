/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticeAttempt.java 功能：练习记录 */
package com.sandy.ruankao.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PracticeAttempt {
  public final long id;
  public final String chapter;
  public final int questionCount;
  public final Integer correctCount;
  public final BigDecimal score;
  // 沿用 JDBC 返回的时间类型，避免改变客户端收到的日期格式。
  public final Object startedAt;
  public final Object submittedAt;

  PracticeAttempt(ResultSet row) throws SQLException {
    id = row.getLong("id");
    chapter = row.getString("chapter");
    questionCount = row.getInt("questionCount");
    correctCount = row.getObject("correctCount", Integer.class);
    score = row.getBigDecimal("score");
    startedAt = row.getObject("startedAt");
    submittedAt = row.getObject("submittedAt");
  }

  public static final class Detail extends PracticeAttempt {
    public final boolean submitted;
    public final List<PracticeQuestion> questions = new ArrayList<>();

    Detail(ResultSet row) throws SQLException {
      super(row);
      submitted = row.getBoolean("submitted");
    }
  }
}
