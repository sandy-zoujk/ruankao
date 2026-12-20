package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.*;

import com.sandy.ruankao.service.TutorialData.*;
import com.sandy.ruankao.service.TutorialFetchService;
import com.sandy.ruankao.service.TutorialService;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
@Transactional
class TutorialModuleIntegrationTest {
  @Autowired TutorialFetchService fetcher;
  @Autowired TutorialService tutorials;
  @Autowired JdbcTemplate jdbc;
  @Autowired com.sandy.ruankao.service.TutorialVersions versions;

  @Test
  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
  void failedSectionRollsBackDraftAndAllowsRetry() throws Exception {
    String url = "https://example.com/rollback";
    jdbc.update("INSERT INTO tutorial_source(source_name,source_url,chapter) VALUES('教材',?,'成本')", url);
    Long source = jdbc.queryForObject("SELECT id FROM tutorial_source WHERE source_url=?", Long.class, url);
    try {
      String body = String.join("", Collections.nCopies(20, "预算与成本控制"));
      TutorialFetchService.FetchResult article =
          fetcher.parseHtml("<article><h2>成本</h2><p>" + body + "</p></article>", url);
      // 同一版本的小节键唯一，第二次写入触发约束异常。
      article.sections.add(article.sections.get(0));
      assertThrows(org.springframework.dao.DataAccessException.class,
          () -> versions.saveDraft(source, article));
      assertTrue(tutorials.versions(source).isEmpty());
      article.sections.remove(1);
      assertTrue(versions.saveDraft(source, article).changed);
      assertEquals(1, tutorials.versions(source).get(0).sectionCount);
    } finally {
      jdbc.update("DELETE FROM tutorial_section WHERE version_id IN (SELECT id FROM tutorial_version WHERE source_id=?)", source);
      jdbc.update("DELETE FROM tutorial_version WHERE source_id=?", source);
      jdbc.update("DELETE FROM tutorial_source WHERE id=?", source);
    }
  }

  @Test
  void unchangedTutorialReusesDraft() throws Exception {
    String url = "https://example.com/duplicate";
    jdbc.update("INSERT INTO tutorial_source(source_name,source_url,chapter) VALUES('教材',?,'风险')", url);
    Long source = jdbc.queryForObject(
        "SELECT id FROM tutorial_source WHERE source_url=?", Long.class, url);
    TutorialFetchService offline = new TutorialFetchService() {
      @Override
      public FetchResult fetch(String address) throws Exception {
        String body = String.join("", Collections.nCopies(20, "风险识别与分析"));
        return parseHtml("<article><h2>风险</h2><p>" + body + "</p></article>", address);
      }
    };
    TutorialService service = new TutorialService(jdbc, offline, versions);
    SyncResult first = service.sync(source);
    SyncResult second = service.sync(source);
    assertEquals(true, first.changed);
    assertEquals(false, second.changed);
    assertEquals(first.versionId, second.versionId);
    assertEquals(1, service.versions(source).size());
  }

  @Test
  void parserSanitizesDangerousHtmlAndSplitsSections() throws Exception {
    String html =
        "<html><head><title>测试教程</title></head><body><article><h1>教程标题</h1>"
            + "<p>这是一段足够长的导读文字，用来验证系统能够正确提取互联网公开教程的正文内容。</p>"
            + "<h2>第一节</h2><p onclick='bad()'>第一节包含足够长的学习内容，用于验证正文提取。</p><script>alert(1)</script>"
            + "<a href='javascript:alert(1)'>危险链接</a><img src='http://bad.test/x.png'>"
            + "<h2>第二节</h2><p>第二节也包含足够长的内容，确保能够生成独立的小节。</p></article></body></html>";
    TutorialFetchService.FetchResult result =
        fetcher.parseHtml(html, "https://example.com/tutorial");
    assertTrue(result.sections.size() >= 2);
    StringBuilder all = new StringBuilder();
    for (TutorialFetchService.SectionData section : result.sections) all.append(section.html);
    String content = all.toString();
    assertFalse(content.contains("script"));
    assertFalse(content.contains("onclick"));
    assertFalse(content.contains("javascript:"));
    assertFalse(content.contains("http://bad.test"));
  }

  @Test
  void urlValidationRejectsNonHttpsAndPrivateHosts() {
    assertThrows(
        IllegalArgumentException.class, () -> fetcher.validatePublicUrl("http://example.com/a"));
    assertThrows(
        IllegalArgumentException.class, () -> fetcher.validatePublicUrl("https://127.0.0.1/a"));
    assertThrows(
        IllegalArgumentException.class, () -> fetcher.validatePublicUrl("https://localhost/a"));
  }

  @Test
  void progressIsUserScopedAndRecalculatedForNewPublishedVersion() {
    long userA = user("tutorial_a"), userB = user("tutorial_b");
    jdbc.update(
        "INSERT INTO tutorial_source(source_name,source_url,chapter) VALUES('开放教程','https://example.com/tutorial','项目风险管理')");
    long source =
        jdbc.queryForObject(
            "SELECT id FROM tutorial_source WHERE source_url='https://example.com/tutorial'",
            Long.class);
    long v1 = version(source, "hash-one", "DRAFT");
    section(v1, "stable-a", "第一节", 1);
    section(v1, "stable-b", "第二节", 2);
    com.fasterxml.jackson.databind.ObjectMapper json =
        new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
    assertFalse(json.valueToTree(tutorials.preview(source, v1)).at("/sections/0").has("completed"));
    assertEquals(2, tutorials.versions(source).get(0).sectionCount);
    assertTrue(tutorials.adminSources().stream().anyMatch(row -> row.id == source && row.draftCount == 1));
    tutorials.publish(source, v1);
    tutorials.setCompleted(userA, source, "stable-a", true);
    assertEquals(1, json.valueToTree(tutorials.detail(userA, source)).at("/sections/0/completed").asInt());
    assertEquals(0, json.valueToTree(tutorials.detail(userB, source)).at("/sections/0/completed").asInt(-1));
    assertEquals(50.0, tutorials.progress(userA).getProgress());
    assertEquals(1, tutorials.progress(userA).chapters.get(0).getCompletedCount());
    assertEquals(2, tutorials.catalog(userA, "项目风险管理").get(0).sectionCount);
    assertEquals(0.0, tutorials.progress(userB).getProgress());
    long v2 = version(source, "hash-two", "DRAFT");
    section(v2, "stable-a", "第一节", 1);
    section(v2, "stable-b", "第二节", 2);
    section(v2, "new-c", "新增小节", 3);
    tutorials.publish(source, v2);
    assertEquals(33.33, tutorials.progress(userA).getProgress());
    assertEquals(3, tutorials.detail(userA, source).sections.size());
  }

  private long user(String name) {
    jdbc.update(
        "INSERT INTO sys_user(username,password_hash,nickname,role,enabled,token_version) VALUES(?,'x',?,'USER',1,0)",
        name,
        name);
    return jdbc.queryForObject("SELECT id FROM sys_user WHERE username=?", Long.class, name);
  }

  private long version(long source, String hash, String status) {
    jdbc.update(
        "INSERT INTO tutorial_version(source_id,title,summary,content_hash,status) VALUES(?,'教程','摘要',?,?)",
        source,
        hash,
        status);
    return jdbc.queryForObject(
        "SELECT id FROM tutorial_version WHERE source_id=? AND content_hash=?",
        Long.class,
        source,
        hash);
  }

  private void section(long version, String key, String title, int seq) {
    jdbc.update(
        "INSERT INTO tutorial_section(version_id,section_key,title,content_html,sequence_no) VALUES(?,?,?,'<p>安全正文内容足够长</p>',?)",
        version,
        key,
        title,
        seq);
  }
}
