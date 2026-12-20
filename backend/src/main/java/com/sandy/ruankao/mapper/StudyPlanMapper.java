package com.sandy.ruankao.mapper;

import com.sandy.ruankao.entity.StudyPlan;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 学习计划数据访问接口，SQL 定义在对应的 MyBatis XML 文件中。
 *
 * @author zoujunke
 */
@Mapper
public interface StudyPlanMapper {
  /**
   * 列出用户的学习计划。
   *
   * @param userId 所属用户编号
   * @return 符合条件的计划列表
   */
  List<StudyPlan> findAll(@Param("userId") Long userId);

  /**
   * 按计划编号和所属用户查询。
   *
   * @param id 计划编号
   * @param userId 所属用户编号
   * @return 计划记录，未找到时返回 null
   */
  StudyPlan findById(@Param("id") Long id, @Param("userId") Long userId);

  /**
   * 读取用户在指定日期区间内的计划。
   *
   * @param userId 所属用户编号
   * @param start 起始日期（含）
   * @param end 结束日期（含）
   * @return 符合条件的计划列表
   */
  List<StudyPlan> findBetween(
      @Param("userId") Long userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

  /**
   * 统计个人计划总数。
   *
   * @param userId 所属用户编号
   * @return 符合条件的计划数量
   */
  long count(@Param("userId") Long userId);

  /**
   * 按完成状态统计个人计划。
   *
   * @param userId 所属用户编号
   * @param completed 计划完成状态
   * @return 符合条件的计划数量
   */
  long countByCompleted(@Param("userId") Long userId, @Param("completed") boolean completed);

  /**
   * 保存计划及所属用户。
   *
   * @param plan 包含用户编号的计划
   * @return 受影响的行数
   */
  int insert(StudyPlan plan);

  /**
   * 仅修改所属用户的计划。
   *
   * @param plan 包含用户编号的计划
   * @return 受影响的行数
   */
  int update(StudyPlan plan);

  /**
   * 在数据库中反转完成状态，避免先查后改。
   *
   * @param id 计划编号
   * @param userId 所属用户编号
   * @return 受影响的行数
   */
  int toggle(@Param("id") Long id, @Param("userId") Long userId);

  /**
   * 按用户和计划编号删除。
   *
   * @param id 计划编号
   * @param userId 所属用户编号
   * @return 受影响的行数
   */
  int delete(@Param("id") Long id, @Param("userId") Long userId);
}
