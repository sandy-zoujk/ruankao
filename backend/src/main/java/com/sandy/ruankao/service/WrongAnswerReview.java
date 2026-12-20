/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：WrongAnswerReview.java 功能：练习错题入库与重新安排复习 */
package com.sandy.ruankao.service;

import com.sandy.ruankao.service.GradedPaper.GradedAnswer;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

final class WrongAnswerReview {
  private final JdbcTemplate jdbc;

  WrongAnswerReview(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  void schedule(Long userId, GradedAnswer answer, LocalDate submittedOn) {
    // 再次答错时保留复习次数，重新安排次日复习。
    LocalDate nextReview = submittedOn.plusDays(1);
    Integer count =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM wrong_question WHERE user_id=? AND source_question_id=?",
            Integer.class,
            userId,
            answer.question.id);
    if (count != null && count > 0) {
      reopenReview(userId, answer, nextReview);
    } else {
      addReview(userId, answer, nextReview);
    }
  }

  private void reopenReview(Long userId, GradedAnswer answer, LocalDate nextReview) {
    jdbc.update(
        "UPDATE wrong_question SET content=?,correct_answer=?,my_answer=?,error_reason='练习答错',mastered=0,next_review_date=? WHERE user_id=? AND source_question_id=?",
        answer.question.reviewPrompt(),
        answer.question.solution(),
        answer.selected,
        nextReview,
        userId,
        answer.question.id);
  }

  private void addReview(Long userId, GradedAnswer answer, LocalDate nextReview) {
    jdbc.update(
        "INSERT INTO wrong_question(user_id,title,content,correct_answer,my_answer,error_reason,review_count,mastered,next_review_date,source_question_id) VALUES(?,?,?,?,?,'练习答错',0,0,?,?)",
        userId,
        "选择题：" + answer.question.questionCode,
        answer.question.reviewPrompt(),
        answer.question.solution(),
        answer.selected,
        nextReview,
        answer.question.id);
  }
}
