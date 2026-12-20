/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：TutorialData.java 功能：教程来源、版本和阅读小节 */
package com.sandy.ruankao.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public final class TutorialData {
  private TutorialData() {}

  public static final class SourceForm {
    public String sourceName;
    public String sourceUrl;
    public String chapter;
    public Object enabled;

    void normalize() {
      sourceName = required(sourceName, "来源名称");
      sourceUrl = required(sourceUrl, "来源网址");
      chapter = required(chapter, "归属章节");
      enabled = enabled == null || Boolean.parseBoolean(enabled.toString());
    }

    private static String required(String value, String label) {
      if (value == null || value.trim().isEmpty())
        throw new IllegalArgumentException(label + "不能为空");
      return value.trim();
    }
  }

  public static final class SyncResult {
    public final long versionId;
    public final boolean changed;
    public final String title;
    public final int sectionCount;

    SyncResult(long versionId, boolean changed, TutorialFetchService.FetchResult article) {
      this.versionId = versionId;
      this.changed = changed;
      title = article.title;
      sectionCount = article.sections.size();
    }
  }

  public static final class Source {
    public final long id;
    public final String sourceName;
    public final String sourceUrl;
    public final String chapter;
    public final Object enabled;
    public final String syncStatus;
    public final String lastError;
    public final Object lastSyncedAt;
    public final Object lastSuccessAt;

    Source(ResultSet row) throws SQLException {
      id = row.getLong("id");
      sourceName = row.getString("sourceName");
      sourceUrl = row.getString("sourceUrl");
      chapter = row.getString("chapter");
      enabled = row.getObject("enabled");
      syncStatus = row.getString("syncStatus");
      lastError = row.getString("lastError");
      lastSyncedAt = row.getObject("lastSyncedAt");
      lastSuccessAt = row.getObject("lastSuccessAt");
    }
  }

  public static final class SourceStatus {
    public final long id;
    public final String sourceName;
    public final String sourceUrl;
    public final String chapter;
    public final Object enabled;
    public final String syncStatus;
    public final Object httpStatus;
    public final String lastError;
    public final Object lastDurationMs;
    public final Object lastSyncedAt;
    public final Object lastSuccessAt;
    public final long draftCount;
    public final long publishedCount;

    SourceStatus(ResultSet row) throws SQLException {
      id = row.getLong("id");
      sourceName = row.getString("source_name");
      sourceUrl = row.getString("source_url");
      chapter = row.getString("chapter");
      enabled = row.getObject("enabled");
      syncStatus = row.getString("sync_status");
      httpStatus = row.getObject("http_status");
      lastError = row.getString("last_error");
      lastDurationMs = row.getObject("last_duration_ms");
      lastSyncedAt = row.getObject("last_synced_at");
      lastSuccessAt = row.getObject("last_success_at");
      draftCount = row.getLong("draft_count");
      publishedCount = row.getLong("published_count");
    }
  }

  public static final class VersionSummary {
    public final long id;
    public final String title;
    public final String summary;
    public final String contentHash;
    public final String status;
    public final Object fetchedAt;
    public final Object publishedAt;
    public final long sectionCount;

    VersionSummary(ResultSet row) throws SQLException {
      id = row.getLong("id");
      title = row.getString("title");
      summary = row.getString("summary");
      contentHash = row.getString("contentHash");
      status = row.getString("status");
      fetchedAt = row.getObject("fetchedAt");
      publishedAt = row.getObject("publishedAt");
      sectionCount = row.getLong("sectionCount");
    }
  }

  public static final class Edition {
    public final long id;
    public final String title;
    public final String summary;
    public final String status;
    public final Object fetchedAt;
    public final Object publishedAt;
    public Source source;
    public List<Section> sections;

    Edition(ResultSet row) throws SQLException {
      id = row.getLong("id");
      title = row.getString("title");
      summary = row.getString("summary");
      status = row.getString("status");
      fetchedAt = row.getObject("fetchedAt");
      publishedAt = row.getObject("publishedAt");
    }
  }

  public static final class Section {
    public final String sectionKey;
    public final String title;
    public final String contentHtml;
    public final int sequenceNo;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public final Object completed;

    Section(ResultSet row, boolean reading) throws SQLException {
      sectionKey = row.getString("sectionKey");
      title = row.getString("title");
      contentHtml = row.getString("contentHtml");
      sequenceNo = row.getInt("sequenceNo");
      completed = !reading ? null : row.getObject("completed");
    }
  }
}
