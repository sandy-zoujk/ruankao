package com.sandy.ruankao.service;

final class StudyRate {
  private StudyRate() {}

  static double percent(long completed, long total) {
    return total == 0 ? 0 : Math.round(completed * 10000.0 / total) / 100.0;
  }
}
