package com.sandy.ruankao.service;

import com.sandy.ruankao.dto.QuestionDraft;
import org.apache.poi.ss.usermodel.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.function.BiConsumer;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.web.multipart.MultipartFile;

/** @author zoujunke */
final class QuestionSheet {
  private static final String WORKBOOK_SUFFIX = ".xlsx";
  static final String[] HEADERS = {
    "题目编号", "章节", "题干", "选项A", "选项B", "选项C", "选项D", "正确答案", "解析", "是否启用"
  };

  private final DataFormatter fmt = new DataFormatter();

  static byte[] template() throws Exception {
    try (Workbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sheet = wb.createSheet("题库");
      Row header = sheet.createRow(0);
      CellStyle style = wb.createCellStyle();
      Font font = wb.createFont();
      font.setBold(true);
      style.setFont(font);
      style.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
      style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
      for (int i = 0; i < HEADERS.length; i++) {
        Cell cell = header.createCell(i);
        cell.setCellValue(HEADERS[i]);
        cell.setCellStyle(style);
        sheet.setColumnWidth(i, i == 2 || i == 8 ? 12000 : 5000);
      }
      Row sample = sheet.createRow(1);
      String[] values = {
        "CB-1001", "项目成本管理", "预算为 50 万元，按预算权重已完成 40%，挣值是多少？",
        "20 万元", "25 万元", "30 万元", "50 万元", "A", "挣值为已完成工作的预算成本，50 × 40% = 20 万元。", "是"
      };
      for (int i = 0; i < values.length; i++) {
        sample.createCell(i).setCellValue(values[i]);
      }
      sheet.createFreezePane(0, 1);
      wb.write(out);
      return out.toByteArray();
    }
  }

  static void readQuestions(MultipartFile file, BiConsumer<Integer, QuestionDraft> acceptRow)
      throws Exception {
    String name = file == null ? null : file.getOriginalFilename();
    if (name == null || file.isEmpty() || !name.toLowerCase(Locale.ROOT).endsWith(WORKBOOK_SUFFIX)) {
      throw new IllegalArgumentException("请上传 .xlsx 格式文件");
    }
    try (InputStream input = file.getInputStream(); Workbook workbook = WorkbookFactory.create(input)) {
      Sheet sheet = workbook.getSheetAt(0);
      QuestionSheet reader = new QuestionSheet(sheet);
      for (int index = 1; index <= sheet.getLastRowNum(); index++) {
        Row row = sheet.getRow(index);
        if (row == null) {
          continue;
        }
        QuestionDraft question = reader.read(row);
        // 只有题号和题干同时为空才跳过，缺一个字段仍需反馈原始行号。
        if (!question.questionCode.isEmpty() || !question.content.isEmpty()) {
          acceptRow.accept(index + 1, question);
        }
      }
    }
  }

  private QuestionSheet(Sheet sheet) {
    Row header = sheet.getRow(0);
    for (int i = 0; i < HEADERS.length; i++) {
      if (header == null || !HEADERS[i].equals(fmt.formatCellValue(header.getCell(i)).trim())) {
        throw new IllegalArgumentException(
            "Excel 表头不符合模板，第 " + (i + 1) + " 列应为“" + HEADERS[i] + "”");
      }
    }
  }

  private QuestionDraft read(Row row) {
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
