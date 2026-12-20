package com.sandy.ruankao.controller;

import com.sandy.ruankao.common.ApiResponse;
import com.sandy.ruankao.dto.EarnedValueInput;
import com.sandy.ruankao.service.EarnedValueReport;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目管理计算工具接口。
 *
 * @author zoujunke
 */
@RestController
@RequestMapping("/calculators")
public class CalculatorController {
  @PostMapping("/earned-value")
  public ApiResponse<EarnedValueReport> earnedValue(@RequestBody EarnedValueInput input) {
    return ApiResponse.ok(new EarnedValueReport(input));
  }
}
