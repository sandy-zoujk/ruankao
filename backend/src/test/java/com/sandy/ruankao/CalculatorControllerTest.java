package com.sandy.ruankao;

import static org.junit.jupiter.api.Assertions.*;

import com.sandy.ruankao.controller.CalculatorController;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sandy.ruankao.dto.EarnedValueInput;
import com.sandy.ruankao.service.EarnedValueReport;
import org.junit.jupiter.api.Test;

/**
 * 挣值分析计算接口单元测试。
 *
 * @author zoujunke
 */
class CalculatorControllerTest {
  private final ObjectMapper json = new ObjectMapper();
  private final CalculatorController controller = new CalculatorController();

  private EarnedValueReport calculate(String payload) throws Exception {
    return controller.earnedValue(json.readValue(payload, EarnedValueInput.class)).getData();
  }

  @Test
  void estimatesUseUnroundedCostIndex() throws Exception {
    EarnedValueReport result = calculate("{\"pv\":100,\"ev\":80,\"ac\":90,\"bac\":200}");
    assertEquals(-10.0, result.cv);
    assertEquals(-20.0, result.sv);
    assertEquals(0.89, result.cpi);
    assertEquals(0.8, result.spi);
    assertEquals(225.0, result.eac);
    assertEquals(-25.0, result.vac);
    assertEquals("成本超支", result.costStatus);
    assertEquals("进度落后", result.scheduleStatus);
    assertEquals(8, json.valueToTree(result).size());
  }

  @Test
  void nullAndMissingAmountsKeepZeroDenominatorConvention() throws Exception {
    EarnedValueReport result = calculate("{\"bac\":300,\"ev\":50,\"ac\":null}");
    assertEquals(0, result.cpi);
    assertEquals(0, result.spi);
    assertEquals(0, result.eac);
    assertEquals(300, result.vac);
  }

  @Test
  void costDirectionUsesVarianceBeforeRounding() throws Exception {
    EarnedValueReport result = calculate("{\"ev\":1,\"ac\":1.001}");
    assertEquals(0, result.cv);
    assertEquals("成本超支", result.costStatus);
  }
}
