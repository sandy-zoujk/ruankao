<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：DashboardView.vue 功能：学习概览页面 -->
<script setup>
import { computed, onMounted, ref } from "vue";
import { dashboardApi } from "../api";
import StudyMetrics from "../components/StudyMetrics.vue";
import MasteryChart from "../components/MasteryChart.vue";
import WeeklyPlans from "../components/WeeklyPlans.vue";
import { localPlanDate } from "../utils/plans";
import { upcomingPlans, examCountdown } from "../utils/dashboard";
import software from "../../software.json";
import "../styles/dashboard.css";

const data = ref(null);
const loading = ref(true);
const today = localPlanDate();
const countdown = examCountdown(software.examDate, today);
const plans = computed(() => upcomingPlans(data.value?.weekPlans || [], today));
const pending = computed(() => plans.value.filter((plan) => !plan.completed).length);
async function load() {
  loading.value = true;
  try {
    data.value = (await dashboardApi.get()).data;
  } catch {
    data.value = null;
  } finally {
    loading.value = false;
  }
}
onMounted(load);
</script>
<template>
  <div class="overview" v-loading="loading" element-loading-text="正在读取学习记录">
    <template v-if="data">
      <div class="page-actions">
        <span
          ><template v-if="countdown">{{ countdown }} · </template>未来 7 天待完成
          <b>{{ pending }}</b> 项计划</span
        >
        <el-button type="primary" @click="$router.push('/plans')">安排学习</el-button>
      </div>
      <StudyMetrics :data="data" />
      <div class="dashboard-grid">
        <section class="panel">
          <header>
            <h2>章节掌握度</h2>
            <span class="legend">低于 60%</span>
          </header>
          <MasteryChart v-if="data.mastery.length" :chapters="data.mastery" />
          <p v-else class="empty">暂无章节记录，请先在章节掌握页更新学习进度。</p>
        </section>
        <section class="panel">
          <header>
            <h2>未来 7 天计划</h2>
            <router-link to="/plans">查看全部 →</router-link>
          </header>
          <WeeklyPlans :plans="plans" :today="today" />
        </section>
      </div>
    </template>
    <div v-else-if="!loading" class="empty">
      学习记录读取失败。<el-button @click="load">重新加载</el-button>
    </div>
  </div>
</template>
