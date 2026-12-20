package com.sandy.ruankao.service;

import com.sandy.ruankao.entity.KnowledgeChapter;
import com.sandy.ruankao.entity.StudyPlan;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 根据个人计划与章节记录计算首页学习指标。
 *
 * @author zoujunke
 */
public final class StudyOverview {
  public final long totalPlans;
  public final long completedPlans;
  public final long wrongQuestions;
  public final long unmasteredQuestions;
  public final List<StudyPlan> weekPlans;
  public final List<ChapterMastery> mastery;

  public static final class PlanCounts {
    public long totalPlans;
    public long completedPlans;
  }

  public static final class ReviewCounts {
    public long wrongQuestions;
    public long unmasteredQuestions;
  }

  public StudyOverview(PlanCounts plans, ReviewCounts reviews,
      List<StudyPlan> weekPlans, List<KnowledgeChapter> chapters) {
    totalPlans = plans.totalPlans;
    completedPlans = plans.completedPlans;
    wrongQuestions = reviews.wrongQuestions;
    unmasteredQuestions = reviews.unmasteredQuestions;
    this.weekPlans = weekPlans;
    mastery = chapters.stream().map(ChapterMastery::new).collect(Collectors.toList());
  }

  /** 首页以整数百分比展示，直接按原始计数舍入，避免先取两位再取整。 */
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
