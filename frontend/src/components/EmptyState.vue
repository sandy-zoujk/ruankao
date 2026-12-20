<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：EmptyState.vue 功能：空列表说明与操作入口 -->
<script setup>
defineProps({ message: String, action: String });
defineEmits(["proceed"]);
</script>
<template>
  <div class="empty">
    <span>{{ message }}</span
    ><el-button @click="$emit('proceed')">{{ action }}</el-button>
  </div>
</template>
<style scoped>
.empty {
  justify-items: center;
  line-height: 22px;
  white-space: normal;
}
</style>
