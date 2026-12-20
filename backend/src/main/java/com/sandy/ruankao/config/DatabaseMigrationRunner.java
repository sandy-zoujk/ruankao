package com.sandy.ruankao.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 为旧版本数据库补齐用户权限和数据隔离字段。
 *
 * @author zoujunke
 */
@Component
@Order(0)
@ConditionalOnProperty(
    name = "app.database-migration.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class DatabaseMigrationRunner implements ApplicationRunner {
  private static final String CHAPTER_TABLE = "knowledge_chapter";
  private static final String LEGACY_CHAPTER_INDEX = "uk_chapter_name";
  private static final Logger log = LoggerFactory.getLogger(DatabaseMigrationRunner.class);
  private final JdbcTemplate jdbcTemplate;

  public DatabaseMigrationRunner(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public void run(ApplicationArguments args) {
    long start = System.nanoTime();
    log.info("开始数据库结构迁移检查");
    addColumnIfMissing("sys_user", "failed_attempts",
        "ALTER TABLE sys_user ADD COLUMN failed_attempts INT NOT NULL DEFAULT 0");
    addColumnIfMissing("sys_user", "locked_until",
        "ALTER TABLE sys_user ADD COLUMN locked_until DATETIME NULL");
    addColumnIfMissing(
        "sys_user",
        "role",
        "ALTER TABLE sys_user ADD COLUMN role VARCHAR(10) NOT NULL DEFAULT 'USER'");
    addColumnIfMissing(
        "sys_user",
        "enabled",
        "ALTER TABLE sys_user ADD COLUMN enabled TINYINT(1) NOT NULL DEFAULT 1");
    addColumnIfMissing(
        "sys_user",
        "token_version",
        "ALTER TABLE sys_user ADD COLUMN token_version INT NOT NULL DEFAULT 0");
    addColumnIfMissing(
        "study_plan", "user_id", "ALTER TABLE study_plan ADD COLUMN user_id BIGINT NULL AFTER id");
    addColumnIfMissing(
        CHAPTER_TABLE,
        "user_id",
        "ALTER TABLE knowledge_chapter ADD COLUMN user_id BIGINT NULL AFTER id");
    addColumnIfMissing(
        "wrong_question",
        "user_id",
        "ALTER TABLE wrong_question ADD COLUMN user_id BIGINT NULL AFTER id");
    addColumnIfMissing(
        "wrong_question",
        "source_question_id",
        "ALTER TABLE wrong_question ADD COLUMN source_question_id BIGINT NULL");

    addIndexIfMissing(
        "study_plan",
        "idx_study_plan_user",
        "ALTER TABLE study_plan ADD INDEX idx_study_plan_user (user_id)");
    addIndexIfMissing(
        CHAPTER_TABLE,
        "idx_chapter_user",
        "ALTER TABLE knowledge_chapter ADD INDEX idx_chapter_user (user_id)");
    addIndexIfMissing(
        "wrong_question",
        "idx_wrong_question_user",
        "ALTER TABLE wrong_question ADD INDEX idx_wrong_question_user (user_id)");
    addIndexIfMissing(
        "wrong_question",
        "uk_wrong_question_source",
        "ALTER TABLE wrong_question ADD UNIQUE INDEX uk_wrong_question_source (user_id, source_question_id)");

    // 旧版本章节名全局唯一；多用户模式下改为同一用户内唯一。
    if (indexExists(CHAPTER_TABLE, LEGACY_CHAPTER_INDEX)) {
      jdbcTemplate.execute("ALTER TABLE knowledge_chapter DROP INDEX uk_chapter_name");
    }
    addIndexIfMissing(
        CHAPTER_TABLE,
        "uk_chapter_user_name",
        "ALTER TABLE knowledge_chapter ADD UNIQUE INDEX uk_chapter_user_name (user_id, name)");
    log.info("数据库结构迁移检查完成 durationMs={}", (System.nanoTime() - start) / 1_000_000);
  }

  private void addColumnIfMissing(String table, String column, String sql) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
            Integer.class,
            table,
            column);
    if (count != null && count == 0) {
      jdbcTemplate.execute(sql);
    }
  }

  private void addIndexIfMissing(String table, String index, String sql) {
    if (!indexExists(table, index)) {
      jdbcTemplate.execute(sql);
    }
  }

  private boolean indexExists(String table, String index) {
    Integer count =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.STATISTICS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ?",
            Integer.class,
            table,
            index);
    return count != null && count > 0;
  }
}
