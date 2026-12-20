package com.sandy.ruankao.service;

import com.sandy.ruankao.entity.StudyPlan;
import com.sandy.ruankao.mapper.StudyPlanMapper;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 个人计划的安排、调整与完成状态切换。
 *
 * @author zoujunke
 */
@Service
public class StudyPlanService {
  private static final Logger log = LoggerFactory.getLogger(StudyPlanService.class);
  private final StudyPlanMapper plans;

  public StudyPlanService(StudyPlanMapper plans) {
    this.plans = plans;
  }

  public List<StudyPlan> calendar(Long userId) {
    return plans.findAll(userId);
  }

  @Transactional(rollbackFor = Exception.class)
  public StudyPlan schedule(Long userId, StudyPlan plan) {
    plan.setId(null);
    plan.setUserId(userId);
    plans.insert(plan);
    log.info("已新增学习计划 userId={} id={}", userId, plan.getId());
    return plans.findById(plan.getId(), userId);
  }

  @Transactional(rollbackFor = Exception.class)
  public Optional<StudyPlan> revise(Long userId, Long id, StudyPlan plan) {
    // 更新列由映射文件明确列出，定位条件只取登录身份和路径编号。
    plan.setUserId(userId);
    plan.setId(id);
    plans.update(plan);
    // 内容未变化时部分驱动也会返回零行，按回读结果区分原值保存和记录不存在。
    Optional<StudyPlan> saved = Optional.ofNullable(plans.findById(id, userId));
    saved.ifPresent(item -> log.info("已更新学习计划 userId={} id={}", userId, item.getId()));
    return saved;
  }

  @Transactional(rollbackFor = Exception.class)
  public Optional<StudyPlan> toggleCompletion(Long userId, Long id) {
    if (plans.toggle(id, userId) == 0) {
      return Optional.empty();
    }
    StudyPlan plan = plans.findById(id, userId);
    log.info("已切换计划状态 userId={} id={} completed={}", userId, id, plan.getCompleted());
    return Optional.of(plan);
  }

  public boolean cancel(Long userId, Long id) {
    boolean removed = plans.delete(id, userId) > 0;
    if (removed) {
      log.info("已删除学习计划 userId={} id={}", userId, id);
    }
    return removed;
  }
}
