package com.sandy.ruankao.mapper;

import com.sandy.ruankao.entity.KnowledgeChapter;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 知识章节数据访问接口，SQL 定义在对应的 MyBatis XML 文件中。
 *
 * @author zoujunke
 */
@Mapper
public interface KnowledgeChapterMapper {
  /**
   * 按优先级降序列出用户的章节。
   *
   * @param userId 所属用户编号
   * @return 符合条件的章节列表
   */
  List<KnowledgeChapter> findAll(@Param("userId") Long userId);

  /**
   * 按完整列表的排序读取指定范围。
   *
   * @param userId 所属用户编号
   * @param limit 本页最多返回的条数
   * @param offset 从零开始跳过的记录数
   * @return 符合条件的章节列表
   */
  List<KnowledgeChapter> findPage(
      @Param("userId") Long userId, @Param("limit") int limit, @Param("offset") long offset);

  /**
   * 按章节和用户共同定位，防止跨账号读取。
   *
   * @param id 章节编号
   * @param userId 所属用户编号
   * @return 章节记录，未找到时返回 null
   */
  KnowledgeChapter findById(@Param("id") Long id, @Param("userId") Long userId);

  /**
   * 统计用户章节总数。
   *
   * @param userId 所属用户编号
   * @return 符合条件的章节数量
   */
  long count(@Param("userId") Long userId);

  /**
   * 保存章节及所属用户。
   *
   * @param chapter 包含用户编号的章节
   * @return 受影响的行数
   */
  int insert(KnowledgeChapter chapter);

  /**
   * 仅更新当前用户拥有的章节。
   *
   * @param chapter 包含用户编号的章节
   * @return 受影响的行数
   */
  int update(KnowledgeChapter chapter);
}
