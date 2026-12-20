package com.sandy.ruankao.service;

import com.sandy.ruankao.service.TutorialData.SyncResult;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 同一来源的草稿、发布与下架操作按来源顺序提交。
 *
 * @author zoujunke
 */
@Service
public class TutorialVersions {
  private static final Logger log = LoggerFactory.getLogger(TutorialVersions.class);
  private final JdbcTemplate jdbc;

  public TutorialVersions(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  private boolean lockSource(Long sourceId) {
    List<Long> locked = jdbc.queryForList(
        "SELECT id FROM tutorial_source WHERE id=? FOR UPDATE", Long.class, sourceId);
    return !locked.isEmpty();
  }

  @Transactional(rollbackFor = Exception.class)
  public SyncResult saveDraft(Long sourceId, TutorialFetchService.FetchResult result) {
    if (!lockSource(sourceId)) {
      throw new IllegalArgumentException("教程来源不存在");
    }
    // 同一来源的内容即使回退到旧版，也复用已有版本，不重复生成草稿。
    List<Long> matches = jdbc.queryForList(
        "SELECT id FROM tutorial_version WHERE source_id=? AND content_hash=?",
        Long.class, sourceId, result.hash);
    boolean changed = matches.isEmpty();
    long versionId = changed ? createDraft(sourceId, result) : matches.get(0);
    jdbc.update(
        "UPDATE tutorial_source SET sync_status='SUCCESS',http_status=?,last_error=NULL,last_duration_ms=?,last_synced_at=CURRENT_TIMESTAMP,last_success_at=CURRENT_TIMESTAMP WHERE id=?",
        result.httpStatus,
        result.durationMs,
        sourceId);
    return new SyncResult(versionId, changed, result);
  }

  private long createDraft(Long sourceId, TutorialFetchService.FetchResult result) {
    KeyHolder kh = new GeneratedKeyHolder();
    jdbc.update(
        c -> {
          PreparedStatement ps =
              c.prepareStatement(
                  "INSERT INTO tutorial_version(source_id,title,summary,content_hash,status) VALUES(?,?,?,?,'DRAFT')",
                  new String[] {"id"});
          ps.setLong(1, sourceId);
          ps.setString(2, result.title);
          ps.setString(3, result.summary);
          ps.setString(4, result.hash);
          return ps;
        },
        kh);
    long versionId = Objects.requireNonNull(kh.getKey()).longValue();
    for (TutorialFetchService.SectionData section : result.sections) {
      jdbc.update(
          "INSERT INTO tutorial_section(version_id,section_key,title,content_html,sequence_no) VALUES(?,?,?,?,?)",
          versionId,
          section.key,
          section.title,
          section.html,
          section.sequence);
    }
    return versionId;
  }

  @Transactional(rollbackFor = Exception.class)
  public void publish(Long sourceId, Long versionId) {
    if (!lockSource(sourceId)) {
      throw new IllegalArgumentException("教程草稿不存在");
    }
    requirePublishable(sourceId, versionId);
    jdbc.update(
        "UPDATE tutorial_version SET status='ARCHIVED' WHERE source_id=? AND status='PUBLISHED' AND id<>?",
        sourceId,
        versionId);
    jdbc.update(
        "UPDATE tutorial_version SET status='PUBLISHED',published_at=CURRENT_TIMESTAMP WHERE id=? AND source_id=?",
        versionId,
        sourceId);
    log.info("教程发布成功 sourceId={} versionId={}", sourceId, versionId);
  }

  private void requirePublishable(Long sourceId, Long versionId) {
    Integer count =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM tutorial_version WHERE id=? AND source_id=? AND status IN ('DRAFT','PUBLISHED')",
            Integer.class,
            versionId,
            sourceId);
    if (count == null || count == 0) {
      throw new IllegalArgumentException("教程草稿不存在");
    }
  }

  @Transactional(rollbackFor = Exception.class)
  public void unpublish(Long sourceId) {
    if (!lockSource(sourceId)) {
      return;
    }
    jdbc.update(
        "UPDATE tutorial_version SET status='ARCHIVED' WHERE source_id=? AND status='PUBLISHED'",
        sourceId);
    log.info("教程下架成功 sourceId={}", sourceId);
  }
}
