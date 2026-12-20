package com.sandy.ruankao.mapper;

import com.sandy.ruankao.entity.SysUser;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 系统用户数据访问接口，SQL 定义在对应的 MyBatis XML 文件中。
 *
 * @author zoujunke
 */
@Mapper
public interface SysUserMapper {
  /**
   * 按登录名查询账号，不返回密码摘要。
   *
   * @param username 登录名
   * @return 账号记录，未找到时返回 null
   */
  SysUser findByUsername(@Param("username") String username);

  /**
   * 按编号读取非凭据字段。
   *
   * @param id 账号编号
   * @return 账号记录，未找到时返回 null
   */
  SysUser findById(@Param("id") Long id);

  /**
   * 按关键词、状态和角色筛选账号。
   *
   * @param keyword 登录名或昵称的部分文字
   * @param enabled 账号启用状态
   * @param role 账号角色
   * @return 符合条件的账号列表
   */
  List<SysUser> findAll(
      @Param("keyword") String keyword,
      @Param("enabled") Boolean enabled,
      @Param("role") String role);

  /**
   * 按相同筛选条件读取一页账号。
   *
   * @param keyword 登录名或昵称的部分文字
   * @param enabled 账号启用状态
   * @param role 账号角色
   * @param limit 本页最多返回的条数
   * @param offset 从零开始跳过的记录数
   * @return 符合条件的账号列表
   */
  List<SysUser> findPage(
      @Param("keyword") String keyword,
      @Param("enabled") Boolean enabled,
      @Param("role") String role,
      @Param("limit") int limit,
      @Param("offset") long offset);

  /**
   * 统计符合列表筛选条件的账号数。
   *
   * @param keyword 登录名或昵称的部分文字
   * @param enabled 账号启用状态
   * @param role 账号角色
   * @return 符合条件的账号数量
   */
  long countFiltered(
      @Param("keyword") String keyword,
      @Param("enabled") Boolean enabled,
      @Param("role") String role);

  /**
   * 保存账号及已编码的密码。
   *
   * @param user 待保存的账号
   * @return 受影响的行数
   */
  int insert(SysUser user);

  /**
   * 启用或停用指定账号。
   *
   * @param id 账号编号
   * @param enabled 账号启用状态
   * @return 受影响的行数
   */
  int updateStatus(@Param("id") Long id, @Param("enabled") boolean enabled);

  /**
   * 调整账号角色。
   *
   * @param id 账号编号
   * @param role 账号角色
   * @return 受影响的行数
   */
  int updateRole(@Param("id") Long id, @Param("role") String role);

  /**
   * 统计可用管理员，供变更前检查。
   *
   * @return 符合条件的账号数量
   */
  long countEnabledAdmins();

  /**
   * 写入新密码摘要。
   *
   * @param id 账号编号
   * @param passwordHash 新密码的摘要
   * @return 受影响的行数
   */
  int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

  /**
   * 登录时锁定账号并读取摘要，串行更新失败次数。
   *
   * @param username 登录名
   * @return 账号记录，未找到时返回 null
   */
  SysUser lockByUsername(@Param("username") String username);

  /**
   * 修改密码时锁定本人账号并读取原摘要。
   *
   * @param id 账号编号
   * @return 账号记录，未找到时返回 null
   */
  SysUser lockById(@Param("id") Long id);

  /**
   * 一并写入失败次数与锁定截止时间。
   *
   * @param id 账号编号
   * @param attempts 连续失败次数
   * @param until 锁定截止时间，未锁定时为空
   * @return 受影响的行数
   */
  int recordFailures(@Param("id") Long id, @Param("attempts") int attempts,
      @Param("until") java.time.LocalDateTime until);

  /**
   * 更新会话版本使旧令牌失效。
   *
   * @param id 账号编号
   * @param version 当前令牌携带的版本号
   * @return 受影响的行数
   */
  int revokeSessions(@Param("id") Long id, @Param("version") Integer version);
}
