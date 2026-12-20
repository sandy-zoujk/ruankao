<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：StudyMetrics.vue 功能：学习指标 -->
<script setup>
defineProps({ data: { type: Object, required: true } });
</script>
<template>
  <section class="panel metrics" aria-label="学习统计">
    <div>
      <span>计划完成率</span><strong>{{ data.completionRate }}%</strong>
      <span>已完成 {{ data.completedPlans }} / {{ data.totalPlans }} 项</span>
    </div>
    <div>
      <span>累计计划</span><strong>{{ data.totalPlans }}</strong
      ><span>剩余 {{ data.totalPlans - data.completedPlans }} 项</span>
    </div>
    <div>
      <span>错题总数</span><strong>{{ data.wrongQuestions }}</strong
      ><span>已掌握 {{ data.wrongQuestions - data.unmasteredQuestions }} 道</span>
    </div>
    <div>
      <span>待掌握错题</span
      ><strong :class="{ pending: data.unmasteredQuestions > 0 }">{{
        data.unmasteredQuestions
      }}</strong>
      <router-link to="/wrong-questions">去复盘</router-link>
    </div>
  </section>
</template>
