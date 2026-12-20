<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：ScreenPages.vue 功能：按屏分页 -->
<script setup>
import { computed, ref, watch } from "vue";
const props = defineProps({
  items: { type: Array, required: true },
  size: { type: Number, required: true },
});
const page = ref(1);
const start = computed(() => (page.value - 1) * props.size);
const rows = computed(() => props.items.slice(start.value, start.value + props.size));
watch(
  () => props.size,
  (size, old) => {
    page.value = Math.floor(((page.value - 1) * old) / size) + 1;
  },
);
watch(
  () => props.items.length,
  (total) => {
    page.value = Math.max(1, Math.min(page.value, Math.ceil(total / props.size)));
  },
);
</script>

<template>
  <slot :rows="rows" :start="start" />
  <el-pagination
    v-if="items.length > size"
    v-model:current-page="page"
    :page-size="size"
    :total="items.length"
    :pager-count="5"
    layout="total, prev, pager, next"
  />
</template>
