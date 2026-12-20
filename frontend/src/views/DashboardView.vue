<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：DashboardView.vue 功能：学习概览页面 -->
<script setup>
import PageSkeleton from "../components/PageSkeleton.vue";
import EmptyState from "../components/EmptyState.vue";
import { computed, onMounted, ref } from "vue";
import { dashboardApi } from "../api";
import StudyMetrics from "../components/StudyMetrics.vue";
import MasteryChart from "../components/MasteryChart.vue";
import WeeklyPlans from "../components/WeeklyPlans.vue";
import { localPlanDate } from "../utils/plans";
import { upcomingPlans, examCountdown } from "../utils/dashboard";
import software from "../../software.json";
import "../styles/dashboard.css";

const range = ref("Top 10");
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
  <div class="overview">
    <PageSkeleton v-if="loading" label="正在读取学习记录" /><template v-else-if="data">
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
            <h2>重点章节掌握度</h2>
            <el-segmented v-model="range" :options="['Top 10', '全部']" aria-label="显示章节范围" />
          </header>
          <div class="chart-scroll" v-if="data.mastery.length">
            <MasteryChart :all="range === '全部'" :chapters="data.mastery" />
          </div>
          <EmptyState
            v-else
            message="暂无章节记录，请先更新学习进度"
            action="查看章节"
            @proceed="$router.push('/chapters')"
          />
        </section>
        <section class="panel">
          <header>
            <h2>未来 7 天计划</h2>
            <router-link to="/plans">查看全部</router-link>
          </header>
          <WeeklyPlans :plans="plans" :today="today" />
        </section>
      </div>
    </template>
    <div v-else-if="!loading" class="empty">
      未能读取学习记录，请检查网络后重试。<el-button @click="load">重新加载</el-button>
    </div>
  </div>
</template>
