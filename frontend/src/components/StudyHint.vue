<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：StudyHint.vue 功能：悬停说明 -->
<script setup>
defineOptions({ inheritAttrs: false });
defineProps({
  as: { type: String, default: "strong" },
  text: String,
});
</script>

<template>
  <el-tooltip
    :content="text"
    :disabled="!text"
    :trigger="['hover', 'focus']"
    :show-after="150"
    :hide-after="80"
    placement="top-start"
    popper-class="study-hint-popup"
  >
    <component :is="as" v-bind="$attrs" class="study-hint" :tabindex="text ? 0 : undefined">
      <slot />
    </component>
  </el-tooltip>
</template>

<style>
.study-hint {
  cursor: help;
}
.study-hint:focus-visible {
  outline: 2px solid var(--primary);
  outline-offset: 3px;
}
.study-hint-popup {
  max-width: min(340px, 85vw);
  line-height: 1.65;
}
</style>
