package com.sandy.ruankao.service;

import com.sandy.ruankao.common.PageResult;
import com.sandy.ruankao.common.PageRequest;
import com.sandy.ruankao.dto.QuestionDraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.ByteArrayOutputStream;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
/** @author zoujunke */
public class QuestionBankService {
  private static final Logger log = LoggerFactory.getLogger(QuestionBankService.class);
  public static final String[] HEADERS = {
    "题目编号", "章节", "题干", "选项A", "选项B", "选项C", "选项D", "正确答案", "解析", "是否启用"
  };
  private static final String QUESTION_FIELDS =
      "chapter=:chapter,content=:content,option_a=:optionA,option_b=:optionB,"
          + "option_c=:optionC,option_d=:optionD,correct_option=:correctOption,"
          + "explanation=:explanation,enabled=:enabled";
  private final JdbcTemplate jdbc;
  private final NamedParameterJdbcTemplate namedJdbc;

  public QuestionBankService(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
    this.jdbc = jdbc;
    this.namedJdbc = namedJdbc;
  }

  public PageResult<QuestionEntry> list(
      String keyword, String chapter, Boolean enabled, int page, int size) {
    PageRequest request = new PageRequest(page, size);
    StringBuilder where = new StringBuilder(" WHERE 1=1");
    MapSqlParameterSource params = new MapSqlParameterSource();
    if (keyword != null && !keyword.trim().isEmpty()) {
      where.append(" AND (question_code LIKE :keyword OR content LIKE :keyword)");
      params.addValue("keyword", "%" + keyword.trim() + "%");
    }
    if (chapter != null && !chapter.trim().isEmpty()) {
      where.append(" AND chapter=:chapter");
      params.addValue("chapter", chapter.trim());
    }
    if (enabled != null) {
      where.append(" AND enabled=:enabled");
      params.addValue("enabled", enabled);
    }
    Long total =
        namedJdbc.queryForObject("SELECT COUNT(*) FROM question_bank" + where, params, Long.class);
    params.addValue("limit", request.size).addValue("offset", request.offset());
    List<QuestionEntry> items =
        namedJdbc.query(
            "SELECT id,question_code AS questionCode,chapter,content,option_a AS optionA,option_b AS optionB,"
                + "option_c AS optionC,option_d AS optionD,correct_option AS correctOption,explanation,enabled,created_at AS createdAt,updated_at AS updatedAt "
                + "FROM question_bank"
                + where
                + " ORDER BY updated_at DESC,id DESC LIMIT :limit OFFSET :offset",
            params,
            (row, index) -> new QuestionEntry(row));
    return new PageResult<>(items, total, request);
  }

  @Transactional(rollbackFor = Exception.class)
  public QuestionDraft save(Long id, QuestionDraft question) {
    question.normalize();
    if (id == null) {
      insertQuestion(question);
    } else {
      int changed = namedJdbc.update(
          "UPDATE question_bank SET question_code=:questionCode," + QUESTION_FIELDS + " WHERE id=:id",
          parameters(question).addValue("id", id));
      if (changed == 0) {
        throw new IllegalArgumentException("题目不存在");
      }
    }
    log.info("题目已保存 questionId={} created={}", id, id == null);
    return question;
  }

  private void insertQuestion(QuestionDraft question) {
    namedJdbc.update(
        "INSERT INTO question_bank(question_code,chapter,content,option_a,option_b,option_c,"
            + "option_d,correct_option,explanation,enabled) VALUES(:questionCode,:chapter,"
            + ":content,:optionA,:optionB,:optionC,:optionD,:correctOption,:explanation,:enabled)",
        parameters(question));
  }

  public void setEnabled(Long id, boolean enabled) {
    int changed = jdbc.update("UPDATE question_bank SET enabled=? WHERE id=?", enabled, id);
    if (changed == 0) {
      throw new IllegalArgumentException("题目不存在");
    }
    log.info("题目启用状态已更新 questionId={} enabled={}", id, enabled);
  }

  @Transactional(rollbackFor = Exception.class)
  public void delete(Long id) {
    Integer used =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM practice_answer WHERE question_id=?", Integer.class, id);
    // 历史试卷仍需读取题干和选项，已组卷的题目只停用。
    if (used != null && used > 0) {
      setEnabled(id, false);
      return;
    }
    int changed = jdbc.update("DELETE FROM question_bank WHERE id=?", id);
    if (changed == 0) {
      throw new IllegalArgumentException("题目不存在");
    }
    log.info("已删除题目 questionId={}", id);
  }

  public byte[] template() throws Exception {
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

  @Transactional(rollbackFor = Exception.class)
  public ImportResult importExcel(MultipartFile file) throws Exception {
    if (file == null
        || file.isEmpty()
        || file.getOriginalFilename() == null
        || !file.getOriginalFilename().toLowerCase().endsWith(".xlsx")) {
      throw new IllegalArgumentException("请上传 .xlsx 格式文件");
    }
    ImportResult report = new ImportResult();
    try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
      Sheet sheet = workbook.getSheetAt(0);
      QuestionSheet reader = new QuestionSheet(sheet);
      for (int index = 1; index <= sheet.getLastRowNum(); index++) {
        Row row = sheet.getRow(index);
        if (row == null) {
          continue;
        }
        QuestionDraft question = reader.read(row);
        if (question.questionCode.isEmpty() && question.content.isEmpty()) {
          continue;
        }
        try {
          question.normalize();
          saveImported(question, report);
        } catch (IllegalArgumentException error) {
          report.errors.add("第 " + (index + 1) + " 行：" + error.getMessage());
        } catch (org.springframework.dao.DataAccessException error) {
          log.warn("题库写入失败 row={} reason={}", index + 1, error.getClass().getSimpleName());
          report.errors.add("第 " + (index + 1) + " 行：写入失败，请核对题号及字段长度");
        }
      }
    }
    log.info("题库导入汇总 inserted={} updated={} failed={}",
        report.inserted, report.updated, report.getFailed());
    return report;
  }

  private void saveImported(QuestionDraft question, ImportResult report) {
    Integer existing = jdbc.queryForObject(
        "SELECT COUNT(*) FROM question_bank WHERE question_code=?",
        Integer.class, question.questionCode);
    if (existing == null || existing == 0) {
      insertQuestion(question);
      report.inserted++;
      return;
    }
    // 沿用数据库的题号匹配规则，更新时保留原题号的大小写。
    namedJdbc.update(
        "UPDATE question_bank SET " + QUESTION_FIELDS + " WHERE question_code=:questionCode",
        parameters(question));
    report.updated++;
  }

  public static final class ImportResult {
    public int inserted;
    public int updated;
    public final List<String> errors = new ArrayList<>();

    public int getFailed() {
      return errors.size();
    }
  }

  private static MapSqlParameterSource parameters(QuestionDraft question) {
    return new MapSqlParameterSource()
        .addValue("questionCode", question.questionCode)
        .addValue("chapter", question.chapter)
        .addValue("content", question.content)
        .addValue("optionA", question.optionA)
        .addValue("optionB", question.optionB)
        .addValue("optionC", question.optionC)
        .addValue("optionD", question.optionD)
        .addValue("correctOption", question.correctOption)
        .addValue("explanation", question.explanation)
        .addValue("enabled", question.enabled);
  }
}
