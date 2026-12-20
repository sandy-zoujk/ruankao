package com.sandy.ruankao.service;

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

  public Map<String, Object> list(
      String keyword, String chapter, Boolean enabled, int page, int size) {
    page = Math.max(1, page);
    size = Math.max(1, Math.min(100, size));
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
    params.addValue("limit", size).addValue("offset", (page - 1) * size);
    List<Map<String, Object>> items =
        namedJdbc.query(
            "SELECT id,question_code AS questionCode,chapter,content,option_a AS optionA,option_b AS optionB,"
                + "option_c AS optionC,option_d AS optionD,correct_option AS correctOption,explanation,enabled,created_at AS createdAt,updated_at AS updatedAt "
                + "FROM question_bank"
                + where
                + " ORDER BY updated_at DESC,id DESC LIMIT :limit OFFSET :offset",
            params,
            (rs, n) -> row(rs));
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("items", items);
    result.put("total", total);
    result.put("page", page);
    result.put("size", size);
    log.debug("题库查询完成 page={} size={} count={}", page, size, items.size());
    return result;
  }

  @Transactional
  public Map<String, Object> save(Long id, Map<String, Object> input) {
    Map<String, Object> question = normalize(input);
    if (id == null) {
      insertQuestion(question);
    } else {
      int changed = namedJdbc.update(
          "UPDATE question_bank SET question_code=:questionCode," + QUESTION_FIELDS + " WHERE id=:id",
          new MapSqlParameterSource(question).addValue("id", id));
      if (changed == 0) throw new IllegalArgumentException("题目不存在");
    }
    log.info("题目已保存 questionId={} created={}", id, id == null);
    return question;
  }

  private void insertQuestion(Map<String, Object> question) {
    namedJdbc.update(
        "INSERT INTO question_bank(question_code,chapter,content,option_a,option_b,option_c,"
            + "option_d,correct_option,explanation,enabled) VALUES(:questionCode,:chapter,"
            + ":content,:optionA,:optionB,:optionC,:optionD,:correctOption,:explanation,:enabled)",
        question);
  }

  public void setEnabled(Long id, boolean enabled) {
    if (jdbc.update("UPDATE question_bank SET enabled=? WHERE id=?", enabled, id) == 0)
      throw new IllegalArgumentException("题目不存在");
    log.info("题目启用状态已更新 questionId={} enabled={}", id, enabled);
  }

  @Transactional
  public void delete(Long id) {
    Integer used =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM practice_answer WHERE question_id=?", Integer.class, id);
    if (used != null && used > 0) {
      setEnabled(id, false);
      return;
    }
    if (jdbc.update("DELETE FROM question_bank WHERE id=?", id) == 0)
      throw new IllegalArgumentException("题目不存在");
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
        "PM-001", "项目整合管理", "示例题干（导入前请删除示例行）", "选项A", "选项B", "选项C", "选项D", "A", "答案解析", "是"
      };
      for (int i = 0; i < values.length; i++) sample.createCell(i).setCellValue(values[i]);
      sheet.createFreezePane(0, 1);
      wb.write(out);
      return out.toByteArray();
    }
  }

  @Transactional
  public Map<String, Object> importExcel(MultipartFile file) throws Exception {
    if (file == null
        || file.isEmpty()
        || file.getOriginalFilename() == null
        || !file.getOriginalFilename().toLowerCase().endsWith(".xlsx"))
      throw new IllegalArgumentException("请上传 .xlsx 格式文件");
    log.info("开始导入题库 sizeBytes={}", file.getSize());
    int inserted = 0, updated = 0;
    List<String> errors = new ArrayList<>();
    try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
      Sheet sheet = wb.getSheetAt(0);
      DataFormatter fmt = new DataFormatter();
      validateHeader(sheet, fmt);
      for (int r = 1; r <= sheet.getLastRowNum(); r++) {
        Row row = sheet.getRow(r);
        if (row == null) continue;
        Map<String, Object> question = readQuestion(row, fmt);
        if (String.valueOf(question.get("questionCode")).trim().isEmpty()
            && String.valueOf(question.get("content")).trim().isEmpty()) continue;
        try {
          question = normalize(question);
          Integer existing = jdbc.queryForObject(
              "SELECT COUNT(*) FROM question_bank WHERE question_code=?",
              Integer.class, question.get("questionCode"));
          if (existing != null && existing > 0) {
            // 题号是导入匹配条件，保留库中原有的大小写。
            namedJdbc.update(
                "UPDATE question_bank SET " + QUESTION_FIELDS + " WHERE question_code=:questionCode",
                question);
            updated++;
          } else {
            insertQuestion(question);
            inserted++;
          }
        } catch (Exception e) {
          errors.add("第 " + (r + 1) + " 行：" + e.getMessage());
        }
      }
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("inserted", inserted);
    result.put("updated", updated);
    result.put("failed", errors.size());
    result.put("errors", errors);
    log.info("题库导入汇总 inserted={} updated={} failed={}", inserted, updated, errors.size());
    return result;
  }

  private static void validateHeader(Sheet sheet, DataFormatter fmt) {
    Row header = sheet.getRow(0);
    for (int i = 0; i < HEADERS.length; i++)
      if (header == null || !HEADERS[i].equals(fmt.formatCellValue(header.getCell(i)).trim()))
        throw new IllegalArgumentException(
            "Excel 表头不符合模板，第 " + (i + 1) + " 列应为“" + HEADERS[i] + "”");
  }

  private static Map<String, Object> readQuestion(Row row, DataFormatter fmt) {
    Map<String, Object> question = new LinkedHashMap<>();
    question.put("questionCode", text(fmt, row, 0));
    question.put("chapter", text(fmt, row, 1));
    question.put("content", text(fmt, row, 2));
    question.put("optionA", text(fmt, row, 3));
    question.put("optionB", text(fmt, row, 4));
    question.put("optionC", text(fmt, row, 5));
    question.put("optionD", text(fmt, row, 6));
    question.put("correctOption", text(fmt, row, 7));
    question.put("explanation", text(fmt, row, 8));
    question.put("enabled", !"否".equals(text(fmt, row, 9)));
    return question;
  }

  private static String text(DataFormatter fmt, Row row, int col) {
    return fmt.formatCellValue(row.getCell(col)).trim();
  }

  private static String required(Map<String, Object> question, String key, String label) {
    String value = Objects.toString(question.get(key), "").trim();
    if (value.isEmpty()) throw new IllegalArgumentException(label + "不能为空");
    return value;
  }

  private Map<String, Object> normalize(Map<String, Object> input) {
    Map<String, Object> question = new LinkedHashMap<>();
    question.put("questionCode", required(input, "questionCode", "题目编号"));
    question.put("chapter", required(input, "chapter", "章节"));
    question.put("content", required(input, "content", "题干"));
    question.put("optionA", required(input, "optionA", "选项A"));
    question.put("optionB", required(input, "optionB", "选项B"));
    question.put("optionC", required(input, "optionC", "选项C"));
    question.put("optionD", required(input, "optionD", "选项D"));
    String answer = required(input, "correctOption", "正确答案").toUpperCase();
    if (!answer.matches("[A-D]")) throw new IllegalArgumentException("正确答案只能是 A、B、C 或 D");
    question.put("correctOption", answer);
    question.put("explanation", Objects.toString(input.get("explanation"), "").trim());
    question.put(
        "enabled",
        input.get("enabled") == null || Boolean.parseBoolean(String.valueOf(input.get("enabled"))));
    return question;
  }

  private Map<String, Object> row(java.sql.ResultSet rs) throws java.sql.SQLException {
    Map<String, Object> m = new LinkedHashMap<>();
    String[] cols = {
      "id",
      "questionCode",
      "chapter",
      "content",
      "optionA",
      "optionB",
      "optionC",
      "optionD",
      "correctOption",
      "explanation",
      "enabled",
      "createdAt",
      "updatedAt"
    };
    for (String c : cols) m.put(c, rs.getObject(c));
    return m;
  }
}
