/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：StudyOverview.java 功能：学习计划完成率、错题统计和章节掌握度 */
package com.sandy.ruankao.service;

import com.sandy.ruankao.entity.KnowledgeChapter;
import com.sandy.ruankao.entity.StudyPlan;
import java.util.List;
import java.util.stream.Collectors;

public final class StudyOverview {
  public final long totalPlans;
  public final long completedPlans;
  public final long wrongQuestions;
  public final long unmasteredQuestions;
  public final List<StudyPlan> weekPlans;
  public final List<ChapterMastery> mastery;

  public StudyOverview(long totalPlans, long completedPlans, long wrongQuestions,
      long unmasteredQuestions, List<StudyPlan> weekPlans, List<KnowledgeChapter> chapters) {
    this.totalPlans = totalPlans;
    this.completedPlans = completedPlans;
    this.wrongQuestions = wrongQuestions;
    this.unmasteredQuestions = unmasteredQuestions;
    this.weekPlans = weekPlans;
    mastery = chapters.stream().map(ChapterMastery::new).collect(Collectors.toList());
  }

  // 首页以整数百分比展示，直接按原始计数舍入，避免先取两位再取整。
  public long getCompletionRate() {
    return totalPlans == 0 ? 0 : Math.round(completedPlans * 100.0 / totalPlans);
  }

  public static final class ChapterMastery {
    public final String name;
    public final Integer mastery;
    public final Integer priority;

    ChapterMastery(KnowledgeChapter chapter) {
      name = chapter.getName();
      mastery = chapter.getMastery();
      priority = chapter.getPriority();
    }
  }
}
