<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：WeeklyPlans.vue 功能：七日计划 -->
<script setup>
import { groupPlans } from "../utils/dashboard";
import EmptyState from "./EmptyState.vue";
defineProps({ plans: Array, today: String });
const weekday = new Intl.DateTimeFormat("zh-CN", { weekday: "short" });
const dateLabel = (date) => date.slice(5) + " " + weekday.format(new Date(date + "T12:00:00"));
</script>
<template>
  <div v-if="plans.length" class="week-list">
    <section
      v-for="group in groupPlans(plans)"
      :key="group.date"
      class="day"
      :class="{ today: group.date === today }"
    >
      <time :datetime="group.date"
        >{{ group.date === today ? "今天 " : "" }}{{ dateLabel(group.date) }}</time
      >
      <div v-for="plan in group.items" :key="plan.id" class="task">
        <span :class="{ finished: plan.completed }" :title="plan.title">{{ plan.title }}</span>
        <el-tag :type="plan.completed ? 'info' : 'primary'">{{ plan.category }}</el-tag>
        <span>{{ plan.durationMinutes }} 分钟</span>
      </div>
    </section>
  </div>
  <EmptyState
    v-else
    message="未来七天还没有学习安排"
    action="添加学习计划"
    @proceed="$router.push('/plans')"
  />
</template>
