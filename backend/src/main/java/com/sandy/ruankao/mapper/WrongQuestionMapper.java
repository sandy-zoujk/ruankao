package com.sandy.ruankao.mapper;

import com.sandy.ruankao.entity.WrongQuestion;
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
   * 更新复习结果和下次复习时间。
   *
   * @param question 包含用户编号的错题
   * @return 受影响的行数
   */
  int updateReview(WrongQuestion question);

  /**
   * 仅移除当前用户的错题。
   *
   * @param id 错题编号
   * @param userId 所属用户编号
   * @return 受影响的行数
   */
  int delete(@Param("id") Long id, @Param("userId") Long userId);
}
