package com.sandy.ruankao.service;

import com.sandy.ruankao.service.TutorialFetchService.FetchResult;
import com.sandy.ruankao.service.TutorialFetchService.SectionData;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.safety.Safelist;

/**
 * 从已下载的正文生成有序小节，保留旧版本的小节标识与内容指纹算法。
 *
 * @author zoujunke
 */
final class TutorialArticleParser {
  private static final String ALLOWED_PROTOCOL = "https";
  private static final String IMAGE_SELECTOR = "img[src]";
  private static final int MAX_SUMMARY_LENGTH = 180;
  private static final int MIN_ARTICLE_LENGTH = 80;
  private static final int MIN_SECTION_LENGTH = 20;

  FetchResult parse(String html, String baseUri) throws Exception {
    Document doc = Jsoup.parse(html, baseUri);
    Element root = articleBody(doc);
    String title = doc.title().trim();
    Element h1 = root.selectFirst("h1");
    if (h1 != null && !h1.text().trim().isEmpty()) {
      title = h1.text().trim();
    }
    if (title.isEmpty()) {
      title = "未命名教程";
    }
    List<SectionData> sections = splitSections(root, baseUri);
    String summary = doc.select("meta[name=description]").attr("content").trim();
    if (summary.isEmpty()) {
      summary = root.text().substring(0, Math.min(MAX_SUMMARY_LENGTH, root.text().length()));
    }
    return new FetchResult(title, summary, fingerprint(title, sections), sections);
  }

  private Element articleBody(Document doc) {
    doc.select(
            "script,style,noscript,iframe,form,button,nav,footer,aside,.advertisement,.ads,.comment")
        .remove();
    Element root = doc.selectFirst("article");
    if (root == null) {
      root = doc.selectFirst("main");
    }
    if (root == null) {
      root = doc.body();
    }
    if (root == null || root.text().trim().length() < MIN_ARTICLE_LENGTH) {
      throw new IllegalArgumentException("未能提取到足够的教程正文");
    }
    return root;
  }

  private List<SectionData> splitSections(Element root, String baseUri) throws Exception {
    List<SectionData> sections = new ArrayList<>();
    String currentTitle = "导读";
    List<Node> nodes = new ArrayList<>();
    Map<String, Integer> duplicate = new HashMap<>(16);
    for (Node node : new ArrayList<>(root.childNodes())) {
      if (isSectionHeading(node)) {
        addSection(sections, currentTitle, nodes, baseUri, duplicate);
        currentTitle = ((Element) node).text().trim();
        nodes = new ArrayList<>();
      } else {
        nodes.add(node.clone());
      }
    }
    addSection(sections, currentTitle, nodes, baseUri, duplicate);
    if (sections.isEmpty()) {
      throw new IllegalArgumentException("网页正文没有可发布的小节");
    }
    return sections;
  }

  private boolean isSectionHeading(Node node) {
    if (!(node instanceof Element)) {
      return false;
    }
    String tag = ((Element) node).tagName();
    return "h2".equals(tag) || "h3".equals(tag);
  }

  private String fingerprint(String title, List<SectionData> sections) throws Exception {
    // 与已存版本保持相同拼接顺序，摘要变化不产生新版本。
    StringBuilder content = new StringBuilder(title);
    for (SectionData section : sections) {
      content.append(section.title).append(section.html);
    }
    return sha256(content.toString());
  }

  private void addSection(
      List<SectionData> out,
      String title,
      List<Node> nodes,
      String baseUri,
      Map<String, Integer> duplicate)
      throws Exception {
    Element holder = new Element("div");
    for (Node n : nodes) {
      holder.appendChild(n);
    }
    String text = holder.text().trim();
    if (text.length() < MIN_SECTION_LENGTH) {
      return;
    }
    holder.select("a[href]").attr("target", "_blank").attr("rel", "noopener noreferrer");
    for (Element img : holder.select(IMAGE_SELECTOR)) {
      String abs = img.absUrl("src");
      if (!abs.startsWith("https://")) {
        img.remove();
      } else {
        img.attr("src", abs);
      }
    }
    Safelist safe =
        Safelist.relaxed()
            .addTags("table", "thead", "tbody", "tr", "th", "td", "pre", "code")
            .addAttributes("a", "target", "rel", "title")
            .addAttributes("img", "alt", "title")
            .addProtocols("a", "href", ALLOWED_PROTOCOL)
            .addProtocols("img", "src", ALLOWED_PROTOCOL);
    String clean =
        Jsoup.clean(holder.html(), baseUri, safe, new Document.OutputSettings().prettyPrint(false));
    if (Jsoup.parse(clean).text().trim().length() < MIN_SECTION_LENGTH) {
      return;
    }
    String base = sha256(title.trim().toLowerCase()).substring(0, 24);
    int occurrence = duplicate.merge(base, 1, Integer::sum);
    out.add(new SectionData(base + (occurrence > 1 ? "-" + occurrence : ""), title, clean, out.size() + 1));
  }

  private static String sha256(String value) throws Exception {
    MessageDigest md = MessageDigest.getInstance("SHA-256");
    byte[] bytes = md.digest(value.getBytes(StandardCharsets.UTF_8));
    StringBuilder s = new StringBuilder();
    for (byte b : bytes) {
      s.append(String.format("%02x", b));
    }
    return s.toString();
  }
}
