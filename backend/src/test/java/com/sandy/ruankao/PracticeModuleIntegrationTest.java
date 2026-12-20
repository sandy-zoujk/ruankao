/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PracticeModuleIntegrationTest.java 功能：练习流程测试 */
package com.sandy.ruankao;

import com.sandy.ruankao.dto.QuestionDraft;
import com.sandy.ruankao.dto.PracticeSubmission;
import static org.junit.jupiter.api.Assertions.*;

import com.sandy.ruankao.service.PracticeQuestion;
import com.sandy.ruankao.service.PracticeAttempt;
import com.sandy.ruankao.service.PracticeService;
import com.sandy.ruankao.service.QuestionBankService;
import java.io.ByteArrayOutputStream;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@Transactional
class PracticeModuleIntegrationTest {
  @Autowired PracticeService practice;
  @Autowired QuestionBankService bank;
  @Autowired JdbcTemplate jdbc;

  @Test
  void partialSubmissionUsesWholePaperAsDenominator() {
    long user = createUser("partial_score");
    for (int index = 1; index <= 3; index++)
      bank.save(null, question("PART-" + index, "A", "部分作答" + index));
    PracticeAttempt.Detail paper = practice.create(user, "项目整合管理", 3);
    long id = paper.id;
    List<Long> ids = jdbc.queryForList(
        "SELECT question_id FROM practice_answer WHERE attempt_id=?", Long.class, id);
    PracticeSubmission answers = new PracticeSubmission();
    answers.answers = new ArrayList<>();
    for (Long questionId : ids.subList(0, 2))
      answers.answers.add(new PracticeSubmission.Answer(questionId, " a "));
    PracticeAttempt.Detail report = practice.submit(user, id, answers);
    assertEquals(66.67, report.score.doubleValue());
    assertEquals(66.67, practice.stats(user).getAccuracy());
  }

  @Test
  void unansweredQuestionReturnsToReviewAfterMastery() {
    long user = createUser("skip_review");
    bank.save(null, question("SKIP-01", "A", "漏答题"));
    for (int round = 0; round < 2; round++) {
      long id = practice.create(user, "项目整合管理", 1).id;
      PracticeAttempt.Detail result = practice.submit(user, id, new PracticeSubmission());
      assertEquals(0.0, result.score.doubleValue());
      assertEquals(1, jdbc.queryForObject(
          "SELECT COUNT(*) FROM wrong_question WHERE user_id=? AND mastered=0 AND my_answer IS NULL",
          Integer.class, user));
      if (round == 0) {
        jdbc.update("UPDATE wrong_question SET mastered=1,review_count=3,next_review_date=NULL WHERE user_id=?", user);
      } else {
        assertEquals(3, jdbc.queryForObject(
            "SELECT review_count FROM wrong_question WHERE user_id=? AND next_review_date=?",
            Integer.class, user, java.time.LocalDate.now().plusDays(1)));
      }
    }
    assertEquals(1, jdbc.queryForObject(
        "SELECT COUNT(*) FROM wrong_question WHERE user_id=?", Integer.class, user));
  }

  @Test
  void exerciseGradesAndKeepsSubmissionIdempotentAndWrongQuestionUnique() {
    long userId = createUser("practice_user");
    jdbc.update(
        "INSERT INTO knowledge_chapter(user_id,name,category) VALUES(?,?,'综合知识')",
        userId,
        "项目整合管理");
    bank.save(null, question("PM-001", "A", "第一题"));
    bank.save(null, question("PM-002", "B", "第二题"));

    PracticeAttempt.Detail attempt = practice.create(userId, "项目整合管理", 2);
    List<PracticeQuestion> questions = attempt.questions;
    assertEquals(2, questions.size());
    assertFalse(questions.get(0) instanceof PracticeQuestion.Review);

    PracticeSubmission answers = new PracticeSubmission();
    answers.answers = new ArrayList<>();
    for (PracticeQuestion question : questions)
      answers.answers.add(new PracticeSubmission.Answer(question.id, "D"));
    PracticeAttempt.Detail result =
        practice.submit(userId, attempt.id, answers);
    int firstCorrect = result.correctCount;
    practice.submit(userId, attempt.id, answers);
    assertEquals(
        firstCorrect,
        jdbc.queryForObject(
            "SELECT correct_count FROM practice_attempt WHERE id=?",
            Integer.class,
            attempt.id));
    assertEquals(
        2 - firstCorrect,
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM wrong_question WHERE user_id=?", Integer.class, userId));
    assertEquals(
        2,
        jdbc.queryForObject(
            "SELECT question_count FROM knowledge_chapter WHERE user_id=?", Integer.class, userId));
  }

  @Test
  void excelImportInsertsThenUpdatesByQuestionCode() throws Exception {
    byte[] first = workbook("EX-001", "原题干");
    QuestionBankService.ImportResult inserted =
        bank.importExcel(
            new MockMultipartFile(
                "file",
                "questions.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                first));
    assertEquals(1, inserted.inserted);
    QuestionBankService.ImportResult updated =
        bank.importExcel(
            new MockMultipartFile(
                "file",
                "questions.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                workbook("EX-001", "更新题干")));
    assertEquals(1, updated.updated);
    assertEquals(
        "更新题干",
        jdbc.queryForObject(
            "SELECT content FROM question_bank WHERE question_code='EX-001'", String.class));
    assertEquals(0, updated.getFailed());
    assertEquals("更新题干", bank.list("EX-001", null, null, 1, 10).items.get(0).content);
    assertTrue(bank.template().length > 1000);
  }

  @Test
  void invalidSpreadsheetRowReportsItsExcelNumberWithoutDiscardingValidRows() throws Exception {
    byte[] valid = workbook("ROW-01", "计算成本偏差时使用哪个公式？");
    try (XSSFWorkbook workbook = new XSSFWorkbook(new java.io.ByteArrayInputStream(valid));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
      workbook.getSheetAt(0).createRow(3).createCell(0).setCellValue("ROW-03");
      workbook.write(bytes);
      QuestionBankService.ImportResult report = bank.importExcel(
          new MockMultipartFile("file", "questions.xlsx", null, bytes.toByteArray()));
      assertEquals(1, report.inserted);
      assertEquals(1, report.getFailed());
      assertTrue(report.errors.get(0).startsWith("第 4 行："));
      assertEquals(1, bank.list("ROW-", null, null, 1, 10).total);
    }
  }

  private long createUser(String name) {
    jdbc.update(
        "INSERT INTO sys_user(username,password_hash,nickname,role,enabled,token_version) VALUES(?,'x',?,'USER',1,0)",
        name,
        name);
    return jdbc.queryForObject("SELECT id FROM sys_user WHERE username=?", Long.class, name);
  }

  private QuestionDraft question(String code, String answer, String content) {
    QuestionDraft draft = new QuestionDraft();
    draft.questionCode = code;
    draft.chapter = "项目整合管理";
    draft.content = content;
    draft.optionA = "A项";
    draft.optionB = "B项";
    draft.optionC = "C项";
    draft.optionD = "D项";
    draft.correctOption = answer;
    draft.explanation = "解析";
    draft.enabled = true;
    return draft;
  }

  private byte[] workbook(String code, String content) throws Exception {
    try (XSSFWorkbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      org.apache.poi.ss.usermodel.Sheet s = wb.createSheet("题库");
      org.apache.poi.ss.usermodel.Row h = s.createRow(0);
      for (int i = 0; i < QuestionBankService.HEADERS.length; i++)
        h.createCell(i).setCellValue(QuestionBankService.HEADERS[i]);
      org.apache.poi.ss.usermodel.Row r = s.createRow(1);
      String[] v = {code, "项目整合管理", content, "A项", "B项", "C项", "D项", "A", "解析", "是"};
      for (int i = 0; i < v.length; i++) r.createCell(i).setCellValue(v[i]);
      wb.write(out);
      return out.toByteArray();
    }
  }
}
