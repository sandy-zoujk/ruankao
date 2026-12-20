package com.sandy.ruankao.service;

import com.sandy.ruankao.service.TutorialService.CatalogEntry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 按当前已发布的小节汇总个人阅读进度。
 *
 * @author zoujunke
 */
public final class TutorialProgress {
  private TutorialProgress() {}

  static ReadingProgress summarize(List<CatalogEntry> catalog) {
    ReadingProgress overall = new ReadingProgress();
    Map<String, ChapterProgress> chapters = new LinkedHashMap<>();
    // 以小节数加权，长短不同的教程不能直接平均完成率。
    for (CatalogEntry tutorial : catalog) {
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
}
