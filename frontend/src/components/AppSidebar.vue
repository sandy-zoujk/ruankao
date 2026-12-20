<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：AppSidebar.vue 功能：模块导航 -->
<script setup>
import { useRoute } from "vue-router";
import software from "../../software.json";
defineProps({ admin: Boolean });
defineEmits(["about"]);
const route = useRoute();
const study = [
  ["/", "学习总览", "M3 3h7v8H3z M14 3h7v5h-7z M3 15h7v6H3z M14 12h7v9h-7z"],
  ["/plans", "学习计划", "M4 5h16v16H4z M8 3v4m8-4v4M4 10h16m-12 5 3 3 5-5"],
  ["/chapters", "章节掌握", "M4 20V10h4v10zm6 0V4h4v16zm6 0V7h4v13z"],
  ["/practice", "选择题练习", "M14 4H4v16h16v-9M9 15l1-4 9-9 3 3-9 9z"],
  ["/tutorials", "在线教程", "M12 6Q7 3 2 5v14q5-2 10 1 5-3 10-1V5q-5-2-10 1v14"],
  ["/wrong-questions", "错题复盘", "M4 10a8 8 0 1 1 1 7M4 5v5h5m3-3v6m0 3v.5"],
  ["/calculator", "挣值计算器", "M5 2h14v20H5zM8 6h8M9 11h1m4 0h1m-6 4h1m4 0h1m-6 3h1m4 0h1"],
];
const management = [
  ["/question-bank", "题库管理", "M4 3h16v13H4zM8 7h8m-8 4h5M4 20h16"],
  [
    "/tutorial-sources",
    "教程来源",
    "M9 15l6-6m-4-2 3-3a4 4 0 0 1 6 6l-3 3m-4 4-3 3a4 4 0 0 1-6-6l3-3",
  ],
  [
    "/users",
    "用户管理",
    "M12 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0zM2 20a6 6 0 0 1 12 0M16 4a4 4 0 0 1 0 8m1 3q5 0 5 5",
  ],
];
</script>
<template>
  <aside class="sidebar">
    <router-link class="brand" to="/">
      <svg viewBox="0 0 32 32" aria-hidden="true">
        <path d="M3 26h8v-8h8v-8h10M3 18h4v-8h8V3h14" />
      </svg>
      <strong>{{ software.shortName }}</strong>
    </router-link>
    <nav v-for="group in admin ? [study, management] : [study]" :key="group[0][0]">
      <span class="nav-heading">{{ group === study ? "备考" : "管理" }}</span>
      <router-link
        v-for="[path, label, icon] in group"
        :key="path"
        :to="path"
        :title="label"
        :aria-label="label"
        :class="{ active: route.path === path }"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="icon" /></svg><span>{{ label }}</span>
      </router-link>
    </nav>
    <footer>
      <span>{{ software.name }} {{ software.version }}</span>
      <button type="button" @click="$emit('about')">关于系统</button>
    </footer>
  </aside>
</template>
