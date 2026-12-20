package com.sandy.ruankao.mapper;

import com.sandy.ruankao.entity.WrongQuestion;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 错题数据访问接口，SQL 定义在对应的 MyBatis XML 文件中。
 *
 * @author zoujunke
 */
@Mapper
public interface WrongQuestionMapper {
  /**
   * 列出用户的错题记录。
   *
   * @param userId 所属用户编号
   * @return 符合条件的错题列表
   */
  List<WrongQuestion> findAll(@Param("userId") Long userId);

  /**
   * 按错题编号和所属用户查询。
   *
   * @param id 错题编号
   * @param userId 所属用户编号
   * @return 错题记录，未找到时返回 null
   */
  WrongQuestion findById(@Param("id") Long id, @Param("userId") Long userId);

  /**
   * 统计个人错题总量。
   *
   * @param userId 所属用户编号
   * @return 符合条件的错题数量
   */
  long count(@Param("userId") Long userId);

  /**
   * 按掌握状态统计个人错题。
   *
   * @param userId 所属用户编号
   * @param mastered 错题掌握状态
   * @return 符合条件的错题数量
   */
  long countByMastered(@Param("userId") Long userId, @Param("mastered") boolean mastered);

  /**
   * 保存用户的错题记录。
   *
   * @param question 包含用户编号的错题
   * @return 受影响的行数
   */
  int insert(WrongQuestion question);

  /**
   * 主动复习时在同一条更新语句内累计次数并记录下一次复习日期。
   *
   * @param id 错题编号
   * @param userId 所属用户编号
   * @param mastered 是否已掌握
   * @param nextReviewDate 已掌握时为空
   * @return 受影响的行数
   */
  int updateReview(@Param("id") Long id, @Param("userId") Long userId,
      @Param("mastered") boolean mastered, @Param("nextReviewDate") LocalDate nextReviewDate);

  /**
   * 仅移除当前用户的错题。
   *
   * @param id 错题编号
   * @param userId 所属用户编号
   * @return 受影响的行数
   */
  int delete(@Param("id") Long id, @Param("userId") Long userId);
}
