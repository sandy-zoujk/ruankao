package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.sandy.ruankao.controller.DashboardController;
import com.sandy.ruankao.controller.KnowledgeChapterController;
import com.sandy.ruankao.controller.StudyPlanController;
import com.sandy.ruankao.controller.WrongQuestionController;
import com.sandy.ruankao.entity.WrongQuestion;
import com.sandy.ruankao.mapper.KnowledgeChapterMapper;
import com.sandy.ruankao.mapper.StudyPlanMapper;
import com.sandy.ruankao.mapper.WrongQuestionMapper;
import com.sandy.ruankao.service.AuthService;
import com.sandy.ruankao.service.StudyOverview.PlanCounts;
import com.sandy.ruankao.service.StudyOverview.ReviewCounts;
import com.sandy.ruankao.service.StudyPlanService;
import com.sandy.ruankao.service.ChapterStudyService;
import java.util.Collections;
import com.sandy.ruankao.common.PageResult;
import org.junit.jupiter.api.Test;

/**
 * 业务接口用户数据隔离测试。
 *
 * @author zoujunke
 */
class DataIsolationControllerTest {
  private final AuthService.UserSession session =
      new AuthService.UserSession(7L, "student", "学生", "USER", true, 0);

  @Test
  void shouldQueryPlansWithCurrentUserId() {
    StudyPlanMapper mapper = mock(StudyPlanMapper.class);
    when(mapper.findAll(7L)).thenReturn(Collections.emptyList());

    new StudyPlanController(new StudyPlanService(mapper)).list(session);

    verify(mapper).findAll(7L);
    verifyNoMoreInteractions(mapper);
  }

  @Test
  void shouldRejectChapterOwnedByAnotherUser() {
    WrongQuestionMapper questionMapper = mock(WrongQuestionMapper.class);
    KnowledgeChapterMapper chapterMapper = mock(KnowledgeChapterMapper.class);
    when(chapterMapper.findById(99L, 7L)).thenReturn(null);

    WrongQuestionController controller = new WrongQuestionController(
        new ChapterStudyService(chapterMapper, questionMapper));
    WrongQuestion question = new WrongQuestion();

    assertThrows(IllegalArgumentException.class, () -> controller.create(session, question, 99L));
    verify(questionMapper, never()).insert(any());
  }

  @Test
  void shouldPageChaptersAndKeepOptionsScopedToCurrentUser() {
    KnowledgeChapterMapper mapper = mock(KnowledgeChapterMapper.class);
    when(mapper.findPage(7L, 100, 200L)).thenReturn(Collections.emptyList());
    when(mapper.count(7L)).thenReturn(14L);
    when(mapper.findAll(7L)).thenReturn(Collections.emptyList());
    KnowledgeChapterController controller = new KnowledgeChapterController(
        new ChapterStudyService(mapper, mock(WrongQuestionMapper.class)));

    PageResult<?> page = controller.list(session, 3, 500).getData();
    controller.options(session);

    assertEquals(14L, page.total);
    assertEquals(3, page.page);
    assertEquals(100, page.size);
    verify(mapper).findPage(7L, 100, 200L);
    verify(mapper).findAll(7L);
  }

  @Test
  void dashboardUsesPersonalCountsAndRoundsOnlyOnce() {
    StudyPlanMapper plans = mock(StudyPlanMapper.class);
    WrongQuestionMapper wrong = mock(WrongQuestionMapper.class);
    KnowledgeChapterMapper chapters = mock(KnowledgeChapterMapper.class);
    DashboardController dashboard = new DashboardController(plans, chapters, wrong);
    PlanCounts calendar = new PlanCounts();
    ReviewCounts reviews = new ReviewCounts();
    when(plans.summarize(7L)).thenReturn(calendar);
    when(wrong.summarize(7L)).thenReturn(reviews);
    assertEquals(0, dashboard.dashboard(session).getData().getCompletionRate());
    calendar.totalPlans = 3;
    calendar.completedPlans = 2;
    reviews.unmasteredQuestions = 5;
    assertEquals(67, dashboard.dashboard(session).getData().getCompletionRate());
    assertEquals(5, dashboard.dashboard(session).getData().unmasteredQuestions);
    verify(chapters, times(3)).findAll(7L);
  }
}
