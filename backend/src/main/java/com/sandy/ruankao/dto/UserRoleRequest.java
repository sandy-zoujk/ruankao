/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：UserRoleRequest.java 功能：用户角色参数 */
package com.sandy.ruankao.dto;

import javax.validation.constraints.NotBlank;

/** @author zoujunke */
public class UserRoleRequest {
  @NotBlank(message = "角色不能为空")
  private String role;

  public String getRole() {
    return role;
  }

  public void setRole(String role) {
    this.role = role;
  }
}
