package com.sandy.ruankao.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.net.*;
import java.util.List;
import java.util.Objects;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

@Service
/** @author zoujunke */
public class TutorialFetchService {
  private static final String ALLOWED_PROTOCOL = "https";
  private static final String ROBOTS_LINE_BREAK = "\\r?\\n";
  private static final int MAX_REDIRECTS = 3;
  private static final Logger log = LoggerFactory.getLogger(TutorialFetchService.class);
  private static final String USER_AGENT = "RuankaoStudyBot/1.0 (+tutorial-source-sync)";
  private static final int MAX_BYTES = 2 * 1024 * 1024;

  public FetchResult fetch(String rawUrl) throws Exception {
    URL url = validatePublicUrl(rawUrl);
    if (!robotsAllowed(url)) {
      throw new IllegalArgumentException("来源网站 robots.txt 不允许抓取该页面");
    }
    long start = System.currentTimeMillis();
    Connection.Response response = null;
    for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
      response =
          Jsoup.connect(url.toString())
              .userAgent(USER_AGENT)
              .timeout(10000)
              .maxBodySize(MAX_BYTES)
              .ignoreHttpErrors(true)
              .followRedirects(false)
              .execute();
      int status = response.statusCode();
      if (status >= 300 && status < 400) {
        String location = response.header("Location");
        if (location == null) {
          throw new IllegalArgumentException("网页重定向缺少目标地址");
        }
        url = validatePublicUrl(new URL(url, location).toString());
        continue;
      }
      if (status < 200 || status >= 300) {
        throw new IllegalArgumentException("网页返回 HTTP " + status);
      }
      String type = Objects.toString(response.contentType(), "").toLowerCase();
      if (!type.contains("text/html")) {
        throw new IllegalArgumentException("来源不是 HTML 网页");
      }
      FetchResult result = parseHtml(response.parse().html(), url.toString());
      result.httpStatus = status;
      result.durationMs = System.currentTimeMillis() - start;
      log.info("教程网页抓取完成 status={} durationMs={} sectionCount={}",
          status, result.durationMs, result.sections.size());
      return result;
    }
    throw new IllegalArgumentException("网页重定向次数过多");
  }

  public FetchResult parseHtml(String html, String baseUri) throws Exception {
    return new TutorialArticleParser().parse(html, baseUri);
  }

  public URL validatePublicUrl(String raw) throws Exception {
    URL url = new URL(raw);
    if (!ALLOWED_PROTOCOL.equalsIgnoreCase(url.getProtocol())) {
      throw new IllegalArgumentException("教程来源必须使用 HTTPS");
    }
    if (url.getUserInfo() != null || url.getHost() == null || url.getHost().trim().isEmpty()) {
      throw new IllegalArgumentException("来源网址无效");
    }
    for (InetAddress address : InetAddress.getAllByName(url.getHost())) {
      byte[] b = address.getAddress();
      boolean ula = b.length == 16 && ((b[0] & 0xfe) == 0xfc);
      boolean linkLocalV6 = b.length == 16 && (b[0] & 0xff) == 0xfe && ((b[1] & 0xc0) == 0x80);
      if (address.isAnyLocalAddress()
          || address.isLoopbackAddress()
          || address.isSiteLocalAddress()
          || address.isLinkLocalAddress()
          || address.isMulticastAddress()
          || ula
          || linkLocalV6) {
        throw new IllegalArgumentException("禁止访问本机或内网地址");
      }
    }
    return url;
  }

  private boolean robotsAllowed(URL target) {
    try {
      URL robots =
          validatePublicUrl(
              new URL(target.getProtocol(), target.getHost(), target.getPort(), "/robots.txt")
                  .toString());
      Connection.Response r =
          Jsoup.connect(robots.toString())
              .userAgent(USER_AGENT)
              .timeout(4000)
              .maxBodySize(256 * 1024)
              .ignoreHttpErrors(true)
              .followRedirects(false)
              .execute();
      if (r.statusCode() != java.net.HttpURLConnection.HTTP_OK) {
        return true;
      }
      boolean applies = false;
      for (String raw : r.body().split(ROBOTS_LINE_BREAK)) {
        String line = raw.split("#", 2)[0].trim();
        if (line.toLowerCase().startsWith("user-agent:")) {
          applies = line.substring(11).trim().equals("*");
        } else if (applies && line.toLowerCase().startsWith("disallow:")) {
          String path = line.substring(9).trim();
          if (!path.isEmpty() && target.getPath().startsWith(path)) {
            return false;
          }
        }
      }
      return true;
    } catch (Exception ignored) {
      log.debug("robots 校验未完成，沿用允许抓取策略");
      return true;
    }
  }

  public static class FetchResult {
    public final String title, summary, hash;
    public final List<SectionData> sections;
    public int httpStatus;
    public long durationMs;

    FetchResult(String title, String summary, String hash, List<SectionData> sections) {
      this.title = title;
      this.summary = summary;
      this.hash = hash;
      this.sections = sections;
    }
  }

  public static class SectionData {
    public final String key, title, html;
    public final int sequence;

    SectionData(String key, String title, String html, int sequence) {
      this.key = key;
      this.title = title;
      this.html = html;
      this.sequence = sequence;
    }
  }
}
