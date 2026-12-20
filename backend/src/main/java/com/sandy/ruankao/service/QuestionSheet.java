/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：QuestionSheet.java 功能：题库表头校验及单行选项读取 */
package com.sandy.ruankao.service;

import com.sandy.ruankao.dto.QuestionDraft;
import org.apache.poi.ss.usermodel.*;
import static com.sandy.ruankao.service.QuestionBankService.HEADERS;

final class QuestionSheet {
  private final DataFormatter fmt = new DataFormatter();

  QuestionSheet(Sheet sheet) {
    Row header = sheet.getRow(0);
    for (int i = 0; i < HEADERS.length; i++)
      if (header == null || !HEADERS[i].equals(fmt.formatCellValue(header.getCell(i)).trim()))
        throw new IllegalArgumentException(
            "Excel 表头不符合模板，第 " + (i + 1) + " 列应为“" + HEADERS[i] + "”");
  }

  QuestionDraft read(Row row) {
    QuestionDraft question = new QuestionDraft();
    question.questionCode = text(row, 0);
    question.chapter = text(row, 1);
    question.content = text(row, 2);
    question.optionA = text(row, 3);
    question.optionB = text(row, 4);
    question.optionC = text(row, 5);
    question.optionD = text(row, 6);
    question.correctOption = text(row, 7);
    question.explanation = text(row, 8);
    question.enabled = !"否".equals(text(row, 9));
    return question;
  }

  private String text(Row row, int col) {
    return fmt.formatCellValue(row.getCell(col)).trim();
  }
}
