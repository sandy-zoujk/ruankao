<!-- 知行软考学习与知识管理系统 V1.0  著作权人：[配置项]  文件：AboutSystem.vue 功能：版本与开源组件 -->
<script setup>
import software from "../../software.json";
const details = [
  ["著作权人", software.owner || "待填写"],
  ["开发完成日期", software.completedOn || "待填写"],
  ["技术栈", "Vue 3、Java、Spring Boot、MySQL"],
  ["前端开源组件", "Vue Router、Pinia、Element Plus、Element Plus Icons、ECharts、Axios"],
  [
    "后端开源组件",
    "MyBatis、Spring JDBC、Spring Security Crypto、JJWT、Apache POI、jsoup、MySQL Connector/J",
  ],
];
</script>
<template>
  <article class="panel software-details">
    <h2>{{ software.name }} {{ software.version }}</h2>
    <dl>
      <div v-for="[label, value] in details" :key="label">
        <dt>{{ label }}</dt>
        <dd>{{ value }}</dd>
      </div>
    </dl>
  </article>
</template>
<style scoped>
.software-details {
  padding: 24px;
  max-width: 900px;
}
dl {
  margin: 20px 0 0;
}
dl div {
  display: grid;
  grid-template-columns: 128px 1fr;
  padding: 16px 0;
  border-top: 1px solid var(--line);
}
dt {
  color: var(--muted);
}
dd {
  margin: 0;
  color: var(--ink);
}
</style>
