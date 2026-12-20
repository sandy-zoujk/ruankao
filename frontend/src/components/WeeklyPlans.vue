<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：WeeklyPlans.vue 功能：七日计划 -->
<script setup>
import ScreenPages from "./ScreenPages.vue";
import { useScreenRows } from "../composables/useScreenRows";
import { groupPlans } from "../utils/dashboard";
defineProps({ plans: Array, today: String });
const pageSize = useScreenRows(396, 72);
const dateLabel = (date) =>
  new Date(date + "T12:00:00").toLocaleDateString("zh-CN", {
    month: "long",
    day: "numeric",
    weekday: "short",
  });
</script>
<template>
  <ScreenPages v-if="plans.length" :size="pageSize" :items="plans" v-slot="{ rows }">
    <section
      v-for="group in groupPlans(rows)"
      :key="group.date"
      class="day"
      :class="{ today: group.date === today }"
    >
      <time :datetime="group.date"
        >{{ group.date === today ? "今天 · " : "" }}{{ dateLabel(group.date) }}</time
      >
      <div v-for="plan in group.items" :key="plan.id" class="task">
        <span :class="{ finished: plan.completed }" :title="plan.title">{{ plan.title }}</span>
        <span
          >{{ plan.completed ? "已完成" : plan.category }} · {{ plan.durationMinutes }} 分钟</span
        >
      </div>
    </section>
  </ScreenPages>
  <p v-else class="empty">未来七天暂无计划，可前往学习计划安排任务。</p>
</template>
