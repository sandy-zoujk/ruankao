/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：TutorialQueries.java 功能：查询教程来源版本及阅读记录 */
package com.sandy.ruankao.service;

import com.sandy.ruankao.service.TutorialData.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

final class TutorialQueries {
  private final JdbcTemplate jdbc;

  TutorialQueries(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  Source source(Long id) {
    List<Source> matches =
        jdbc.query(
            "SELECT id,source_name AS sourceName,source_url AS sourceUrl,chapter,enabled,sync_status AS syncStatus,last_error AS lastError,last_synced_at AS lastSyncedAt,last_success_at AS lastSuccessAt FROM tutorial_source WHERE id=?",
            (row, index) -> new Source(row),
            id);
    if (matches.isEmpty()) throw new IllegalArgumentException("教程来源不存在");
    return matches.get(0);
  }

  Edition version(Long versionId, Long sourceId) {
    String sql =
        "SELECT id,title,summary,status,fetched_at AS fetchedAt,published_at AS publishedAt FROM tutorial_version WHERE source_id=?"
            + (versionId == null ? " AND status='PUBLISHED'" : " AND id=?")
            + " ORDER BY published_at DESC LIMIT 1";
    Object[] args =
        versionId == null ? new Object[] {sourceId} : new Object[] {sourceId, versionId};
    List<Edition> matches =
        jdbc.query(
            sql,
            args,
            (row, index) -> new Edition(row));
    if (matches.isEmpty()) throw new IllegalArgumentException(versionId == null ? "教程尚未发布" : "教程版本不存在");
    return matches.get(0);
  }

  List<Section> sections(Long versionId, Long userId, Long sourceId) {
    if (userId == null)
      return jdbc.query(
          "SELECT section_key AS sectionKey,title,content_html AS contentHtml,sequence_no AS sequenceNo FROM tutorial_section WHERE version_id=? ORDER BY sequence_no",
          (row, index) -> new Section(row, false),
          versionId);
    return jdbc.query(
        "SELECT sec.section_key AS sectionKey,sec.title,sec.content_html AS contentHtml,sec.sequence_no AS sequenceNo,CASE WHEN p.completed=1 THEN 1 ELSE 0 END AS completed FROM tutorial_section sec LEFT JOIN user_tutorial_progress p ON p.user_id=? AND p.source_id=? AND p.section_key=sec.section_key WHERE sec.version_id=? ORDER BY sec.sequence_no",
        (row, index) -> new Section(row, true),
        userId,
        sourceId,
        versionId);
  }

}
