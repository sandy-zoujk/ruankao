<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：PageSkeleton.vue 功能：数据加载时的行占位 -->
<script setup>
defineProps({ label: { type: String, default: "正在加载" } });
</script>
<template>
  <div class="panel skeleton" role="status" :aria-label="label">
    <div v-for="row in 6" :key="row"><span /><span /><span /></div>
  </div>
</template>
<style scoped>
.skeleton {
  padding: 16px 20px;
}
.skeleton div {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  gap: 12%;
  align-items: center;
  height: var(--row);
}
.skeleton span {
  height: 12px;
  background: var(--hover);
  border-radius: var(--radius);
}
.skeleton div:nth-child(even) span:first-child {
  width: 72%;
}
</style>
