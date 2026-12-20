package com.sandy.ruankao.service;

import com.sandy.ruankao.dto.EarnedValueInput;

/**
 * 按当前成本绩效持续到完工的假设估算项目偏差。
 *
 * @author zoujunke
 */
public final class EarnedValueReport {
  public final double cv;
  public final double sv;
  public final double cpi;
  public final double spi;
  public final double eac;
  public final double vac;
  public final String costStatus;
  public final String scheduleStatus;

  public EarnedValueReport(EarnedValueInput input) {
    double costVariance = input.ev - input.ac;
    double scheduleVariance = input.ev - input.pv;
    double costIndex = ratio(input.ev, input.ac);
    double estimatedCost = ratio(input.bac, costIndex);

    // 只在生成输出时舍入，避免用截短的 CPI 预测成本或用舍入后的零判断偏差方向。
    cv = round(costVariance);
    sv = round(scheduleVariance);
    cpi = round(costIndex);
    spi = round(ratio(input.ev, input.pv));
    eac = round(estimatedCost);
    vac = round(input.bac - estimatedCost);
    costStatus = costVariance >= 0 ? "成本节约" : "成本超支";
    scheduleStatus = scheduleVariance >= 0 ? "进度提前" : "进度落后";
  }

  private static double ratio(double numerator, double denominator) {
    return denominator == 0 ? 0 : numerator / denominator;
  }

  private static double round(double value) {
    return Math.round(value * 100.0) / 100.0;
  }
}
