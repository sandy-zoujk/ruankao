<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：AboutSystem.vue 功能：版本与开源组件 -->
<script setup>
import software from "../../software.json";
const details = [
  ["著作权人", software.owner || "待填写"],
  ["开发完成日期", software.completedOn || "待填写"],
  ["技术栈", "Vue 3、Java、Spring Boot、MySQL"],
  [
    "MIT",
    "Vue 3、Vue Router、Pinia、Element Plus、Element Plus Icons、Axios、jsoup、Vite、@vitejs/plugin-vue",
  ],
  [
    "Apache-2.0",
    "ECharts、Spring Boot、Spring JDBC、Spring Security Crypto、MyBatis、JJWT、Apache POI",
  ],
  ["GPL-2.0", "MySQL Connector/J（含 Universal FOSS Exception 1.0）"],
];
</script>
<template>
  <article class="panel software-details">
    <h2>{{ software.name }} {{ software.version }}</h2>
    <dl>
      <template v-for="([label, value], index) in details" :key="label"
        ><h3 v-if="index === 3">开源组件与许可证</h3>
        <div>
          <dt>{{ label }}</dt>
          <dd>{{ value }}</dd>
        </div></template
      >
    </dl>
    <footer>版权所有 © 2026 {{ software.owner || "[著作权人名称]" }}</footer>
  </article>
</template>
<style scoped>
.software-details {
  padding: 20px;
  max-width: 900px;
}
dl {
  margin: 20px 0 0;
}
dl div {
  display: grid;
  grid-template-columns: 128px 1fr;
  padding: 12px 0;
  border-top: 1px solid var(--line);
}
dt {
  color: var(--muted);
}
dd {
  margin: 0;
  color: var(--ink);
}
h3 {
  margin: 12px 0;
  font-size: 16px;
}
footer {
  font-size: 12px;
  color: var(--muted);
  margin-top: 16px;
}
:global(.el-dialog .software-details) {
  padding: 0;
  border: none;
}
</style>
