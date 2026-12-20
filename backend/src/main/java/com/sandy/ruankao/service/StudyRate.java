/* 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：StudyRate.java 功能：学习比例计算 */
package com.sandy.ruankao.service;

final class StudyRate {
  private StudyRate() {}

  static double percent(long completed, long total) {
    return total == 0 ? 0 : Math.round(completed * 10000.0 / total) / 100.0;
  }
}
