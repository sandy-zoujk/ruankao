package com.sandy.ruankao.service;

import com.sandy.ruankao.service.TutorialData.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.PreparedStatement;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** @author zoujunke */
public class TutorialService {
  private static final Logger log = LoggerFactory.getLogger(TutorialService.class);
  private final JdbcTemplate jdbc;
  private final TutorialQueries queries;
  private final TutorialFetchService fetcher;

  public TutorialService(JdbcTemplate jdbc, TutorialFetchService fetcher) {
    this.jdbc = jdbc;
    this.queries = new TutorialQueries(jdbc);
    this.fetcher = fetcher;
  }

  public List<SourceStatus> adminSources() {
    return jdbc.query(
        "SELECT s.id, s.source_name, s.source_url, s.chapter, s.enabled, s.sync_status, "
            + "s.http_status, s.last_error, s.last_duration_ms, s.last_synced_at, s.last_success_at, "
            + "(SELECT COUNT(*) FROM tutorial_version v WHERE v.source_id=s.id AND v.status='DRAFT') AS draft_count, (SELECT COUNT(*) FROM tutorial_version v WHERE v.source_id=s.id AND v.status='PUBLISHED') AS published_count FROM tutorial_source s ORDER BY s.updated_at DESC",
        (row, index) -> new SourceStatus(row));
  }

  public List<VersionSummary> versions(Long sourceId) {
    return jdbc.query(
        "SELECT id,title,summary,content_hash AS contentHash,status,fetched_at AS fetchedAt,published_at AS publishedAt,(SELECT COUNT(*) FROM tutorial_section s WHERE s.version_id=v.id) AS sectionCount FROM tutorial_version v WHERE source_id=? ORDER BY fetched_at DESC",
        (row, index) -> new VersionSummary(row),
        sourceId);
  }

  public SourceForm saveSource(Long id, SourceForm input) throws Exception {
    input.normalize();
    fetcher.validatePublicUrl(input.sourceUrl);
    if (id == null) {
      jdbc.update(
          "INSERT INTO tutorial_source(source_name,source_url,chapter,enabled) VALUES(?,?,?,?)",
          input.sourceName,
          input.sourceUrl,
          input.chapter,
          input.enabled);
    } else if (jdbc.update(
            "UPDATE tutorial_source SET source_name=?,source_url=?,chapter=?,enabled=? WHERE id=?",
            input.sourceName,
            input.sourceUrl,
            input.chapter,
            input.enabled,
            id)
        == 0) {
      throw new IllegalArgumentException("教程来源不存在");
    }
    if (id == null) {
      log.info("已登记教程来源 chapter={}", input.chapter);
    } else {
      log.info("已更新教程来源 sourceId={}", id);
    }
    return input;
  }

  public SyncResult sync(Long sourceId) {
    Source source = queries.source(sourceId);
    long start = System.currentTimeMillis();
    try {
      TutorialFetchService.FetchResult result = fetcher.fetch(source.sourceUrl);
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
      log.info("教程同步成功 sourceId={} versionId={} sectionCount={} changed={} durationMs={}",
          sourceId, versionId, result.sections.size(), changed,
          System.currentTimeMillis() - start);
      return new SyncResult(versionId, changed, result);
    } catch (Exception e) {
      log.error("教程同步失败 sourceId={}", sourceId,
          com.sandy.ruankao.logging.LogExceptions.withoutMessages(e));
      jdbc.update(
          "UPDATE tutorial_source SET sync_status='FAILED',last_error=?,last_duration_ms=?,last_synced_at=CURRENT_TIMESTAMP WHERE id=?",
          "同步失败，请核对来源网址及访问权限",
          System.currentTimeMillis() - start,
          sourceId);
      throw new IllegalArgumentException("同步失败，请核对来源网址及访问权限");
    }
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

  public void unpublish(Long sourceId) {
    jdbc.update(
        "UPDATE tutorial_version SET status='ARCHIVED' WHERE source_id=? AND status='PUBLISHED'",
        sourceId);
    log.info("教程下架成功 sourceId={}", sourceId);
  }

  public Edition preview(Long sourceId, Long versionId) {
    return loadEdition(queries.source(sourceId), versionId, null);
  }

  private Edition loadEdition(Source source, Long versionId, Long readerId) {
    Edition edition = queries.version(versionId, source.id);
    edition.source = source;
    edition.sections = queries.sections(edition.id, readerId, source.id);
    return edition;
  }

  public List<CatalogEntry> catalog(Long userId, String chapter) {
    String condition = chapter == null || chapter.trim().isEmpty() ? "" : " AND s.chapter=?";
    Object[] args =
        condition.isEmpty() ? new Object[] {userId} : new Object[] {userId, chapter.trim()};
    return jdbc.query(
        "SELECT s.id AS sourceId,s.source_name AS sourceName,s.source_url AS sourceUrl,s.chapter,v.id AS versionId,v.title,v.summary,v.published_at AS publishedAt,COUNT(sec.id) AS sectionCount,COUNT(p.id) AS completedCount FROM tutorial_source s JOIN tutorial_version v ON v.source_id=s.id AND v.status='PUBLISHED' JOIN tutorial_section sec ON sec.version_id=v.id LEFT JOIN user_tutorial_progress p ON p.user_id=? AND p.source_id=s.id AND p.section_key=sec.section_key AND p.completed=1 WHERE s.enabled=1"
            + condition
            + " GROUP BY s.id,s.source_name,s.source_url,s.chapter,v.id,v.title,v.summary,v.published_at ORDER BY s.chapter,v.published_at DESC",
        args,
        (rs, n) -> new CatalogEntry(rs));
  }

  public static final class CatalogEntry {
    public final long sourceId;
    public final String sourceName;
    public final String sourceUrl;
    public final String chapter;
    public final long versionId;
    public final String title;
    public final String summary;
    public final Object publishedAt;
    public final long sectionCount;
    public final long completedCount;

    private CatalogEntry(java.sql.ResultSet row) throws java.sql.SQLException {
      sourceId = row.getLong("sourceId");
      sourceName = row.getString("sourceName");
      sourceUrl = row.getString("sourceUrl");
      chapter = row.getString("chapter");
      versionId = row.getLong("versionId");
      title = row.getString("title");
      summary = row.getString("summary");
      publishedAt = row.getObject("publishedAt");
      sectionCount = row.getLong("sectionCount");
      completedCount = row.getLong("completedCount");
    }

    public double getProgress() {
      return StudyRate.percent(completedCount, sectionCount);
    }
  }

  public Edition detail(Long userId, Long sourceId) {
    Source source = queries.source(sourceId);
    Object enabled = source.enabled;
    // 不同 JDBC 驱动可能将启用标志映射为布尔值或数字。
    boolean numericZero = enabled instanceof Number && ((Number) enabled).intValue() == 0;
    if (Boolean.FALSE.equals(enabled) || numericZero) {
      throw new IllegalArgumentException("教程已下架");
    }
    return loadEdition(source, null, userId);
  }

  public ReadingProgress progress(Long userId) {
    ReadingProgress overall = new ReadingProgress();
    Map<String, ChapterProgress> chapters = new LinkedHashMap<>();
    // 以小节数加权，长短不同的教程不能直接平均完成率。
    for (CatalogEntry tutorial : catalog(userId, null)) {
      String chapter = String.valueOf(tutorial.chapter);
      chapters.computeIfAbsent(chapter, ChapterProgress::new).include(tutorial);
      overall.include(tutorial);
    }
    overall.chapters.addAll(chapters.values());
    return overall;
  }

  public static class SectionProgress {
    private long sectionCount;
    private long completedCount;

    void include(CatalogEntry tutorial) {
      sectionCount += tutorial.sectionCount;
      completedCount += tutorial.completedCount;
    }

    public long getSectionCount() { return sectionCount; }
    public long getCompletedCount() { return completedCount; }

    public double getProgress() {
      return StudyRate.percent(completedCount, sectionCount);
    }
  }

  public static final class ChapterProgress extends SectionProgress {
    public final String chapter;

    ChapterProgress(String chapter) {
      this.chapter = chapter;
    }
  }

  public static final class ReadingProgress extends SectionProgress {
    public final List<ChapterProgress> chapters = new ArrayList<>();
  }

  @Transactional(rollbackFor = Exception.class)
  public void setCompleted(Long userId, Long sourceId, String sectionKey, boolean completed) {
    detail(userId, sourceId);
    Integer valid =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM tutorial_section sec JOIN tutorial_version v ON v.id=sec.version_id WHERE v.source_id=? AND v.status='PUBLISHED' AND sec.section_key=?",
            Integer.class,
            sourceId,
            sectionKey);
    if (valid == null || valid == 0) {
      throw new IllegalArgumentException("教程小节不存在");
    }
    // 进度按来源和小节标识关联，换版后标识未变的小节沿用原进度。
    Integer count =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM user_tutorial_progress WHERE user_id=? AND source_id=? AND section_key=?",
            Integer.class,
            userId,
            sourceId,
            sectionKey);
    if (count != null && count > 0) {
      jdbc.update(
          "UPDATE user_tutorial_progress SET completed=?,completed_at=CASE WHEN ? THEN CURRENT_TIMESTAMP ELSE completed_at END WHERE user_id=? AND source_id=? AND section_key=?",
          completed,
          completed,
          userId,
          sourceId,
          sectionKey);
    } else {
      jdbc.update(
          "INSERT INTO user_tutorial_progress(user_id,source_id,section_key,completed) VALUES(?,?,?,?)",
          userId,
          sourceId,
          sectionKey,
          completed);
    }
    log.info("教程学习状态更新成功 userId={} sourceId={} completed={}", userId, sourceId, completed);
  }
}
