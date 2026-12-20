<!-- 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：CalculatorView.vue 功能：挣值计算页面 -->
<script setup>
import StudyHint from "../components/StudyHint.vue";
import { reactive, ref } from "vue";
import { calculatorApi } from "../api";

const amounts = [
  { key: "pv", label: "PV 计划价值", initial: 100 },
  { key: "ev", label: "EV 挣值", initial: 90 },
  { key: "ac", label: "AC 实际成本", initial: 110 },
  { key: "bac", label: "BAC 完工预算", initial: 500 },
];
const form = reactive(Object.fromEntries(amounts.map(({ key, initial }) => [key, initial])));
const result = ref(null);
const loading = ref(false);
async function calculate() {
  loading.value = true;
  try {
    result.value = (await calculatorApi.earnedValue(form)).data;
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div>
    <div class="page-actions">
      <div>
        <StudyHint as="strong" text="输入计划价值、挣值、实际成本和完工预算，快速核对计算过程。"
          >挣值与完工预测</StudyHint
        >
      </div>
    </div>
    <section class="calculator-layout">
      <article class="panel calculator-card">
        <div class="panel-title"><h3>基础数据</h3></div>
        <section class="dialog-form" aria-label="挣值基础数据">
          <div v-for="amount in amounts" :key="amount.key" class="study-field">
            <label :for="amount.key">{{ amount.label }}</label>
            <el-input-number :id="amount.key" v-model="form[amount.key]" :min="0" :precision="2" />
          </div>
          <el-button type="primary" :loading="loading" style="width: 100%" @click="calculate">
            计算挣值指标
          </el-button>
        </section>
        <div class="formula">
          CV = EV − AC　　SV = EV − PV<br />CPI = EV ÷ AC　　SPI = EV ÷ PV<br />EAC = BAC ÷
          CPI　　VAC = BAC − EAC
        </div>
      </article>
      <article class="panel calculator-card">
        <div class="panel-title">
          <h3>计算结果</h3>
          <el-tag v-if="result" :type="result.cpi >= 1 && result.spi >= 1 ? 'success' : 'warning'"
            >项目状态</el-tag
          >
        </div>
        <div v-if="result" class="result-grid">
          <div class="result-item">
            <span>成本偏差 CV</span><strong>{{ result.cv }}</strong
            ><small>{{ result.costStatus }}</small>
          </div>
          <div class="result-item">
            <span>进度偏差 SV</span><strong>{{ result.sv }}</strong
            ><small>{{ result.scheduleStatus }}</small>
          </div>
          <div class="result-item">
            <span>成本绩效指数 CPI</span><strong>{{ result.cpi }}</strong
            ><small>{{ result.cpi >= 1 ? "成本效率良好" : "成本效率偏低" }}</small>
          </div>
          <div class="result-item">
            <span>进度绩效指数 SPI</span><strong>{{ result.spi }}</strong
            ><small>{{ result.spi >= 1 ? "进度符合预期" : "进度需要追赶" }}</small>
          </div>
          <StudyHint as="div" class="result-item" text="按当前 CPI 预测"
            ><span>完工估算 EAC</span><strong>{{ result.eac }}</strong></StudyHint
          >
          <div class="result-item">
            <span>完工偏差 VAC</span><strong>{{ result.vac }}</strong
            ><small>{{ result.vac >= 0 ? "预计有预算结余" : "预计超过预算" }}</small>
          </div>
        </div>
        <div v-else class="empty">核对左侧预算、成本和挣值后，点击“计算挣值指标”。</div>
      </article>
    </section>
  </div>
</template>
