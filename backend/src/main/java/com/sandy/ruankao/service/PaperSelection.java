package com.sandy.ruankao.service;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 试卷记录与抽题查询共用相同的章节范围，空章节表示全题库。
 *
 * @author zoujunke
 */
final class PaperSelection {
  private static final int MIN_QUESTION_COUNT = 1;
  private static final int MAX_QUESTION_COUNT = 100;
  final String chapter;
  final int count;

  PaperSelection(String chapter, int count) {
    if (count < MIN_QUESTION_COUNT || count > MAX_QUESTION_COUNT) {
      throw new IllegalArgumentException("题量必须在 1 到 100 之间");
    }
    this.chapter = chapter == null || chapter.trim().isEmpty() ? null : chapter.trim();
    this.count = count;
  }

  List<Long> draw(JdbcTemplate jdbc) {
    String condition = chapter == null ? "" : " AND chapter=?";
    Object[] args = chapter == null ? new Object[] {count} : new Object[] {chapter, count};
    List<Long> ids =
        jdbc.query(
            "SELECT id FROM question_bank WHERE enabled=1" + condition + " ORDER BY RAND() LIMIT ?",
            args,
            (rs, n) -> rs.getLong(1));
    if (ids.size() < count) {
      throw new IllegalArgumentException("当前条件仅有 " + ids.size() + " 道可用题目");
    }
    return ids;
  }
}
